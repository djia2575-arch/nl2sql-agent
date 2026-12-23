package com.dong.nl2sql.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import com.dong.nl2sql.common.BizException;
import com.dong.nl2sql.common.ErrorCode;
import com.dong.nl2sql.config.Nl2SqlProperties;
import com.dong.nl2sql.dao.DataSourceContext;
import com.dong.nl2sql.dao.QueryDao;
import com.dong.nl2sql.dto.AskRequest;
import com.dong.nl2sql.guard.SqlGuard;
import com.dong.nl2sql.llm.GeneratedSql;
import com.dong.nl2sql.llm.SqlGenerator;
import com.dong.nl2sql.rag.RagService;
import com.dong.nl2sql.rag.RagService.RecallResult;
import com.dong.nl2sql.vo.StageEventVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;

/**
 * 提问流水线 Service：五阶段状态机编排
 * （意图识别 -> RAG 召回与 Schema 裁剪 -> SQL 生成 -> 安全护栏 -> 执行解读），
 * 每阶段通过回调推送事件（SSE），并统计耗时与估算 Token；
 * 执行报错时把错误回喂生成器反思重试，超限后抛出业务异常。
 *
 * @author 董嘉良
 */
@Service
public class AskService {

    private static final Logger log = LoggerFactory.getLogger(AskService.class);

    private final RagService ragService;
    private final SqlGenerator sqlGenerator;
    private final SqlGuard sqlGuard;
    private final QueryDao queryDao;
    private final Nl2SqlProperties properties;

    /**
     * 构造器注入。
     *
     * @param ragService   RAG 召回服务
     * @param sqlGenerator SQL 生成器
     * @param sqlGuard     安全护栏
     * @param queryDao     查询 DAO
     * @param properties   配置
     */
    public AskService(RagService ragService, SqlGenerator sqlGenerator, SqlGuard sqlGuard,
                      QueryDao queryDao, Nl2SqlProperties properties) {
        this.ragService = ragService;
        this.sqlGenerator = sqlGenerator;
        this.sqlGuard = sqlGuard;
        this.queryDao = queryDao;
        this.properties = properties;
    }

    /**
     * 执行完整流水线。
     *
     * @param request  提问请求
     * @param listener 阶段事件监听器（SSE 推送或收集列表）
     * @return 最终执行结果事件
     */
    public StageEventVO ask(AskRequest request, Consumer<StageEventVO> listener) {
        long start = System.currentTimeMillis();
        String question = request.question().trim();
        emit(listener, StageEventVO.of("意图识别", "问题：" + question, elapsed(start), 0));

        RecallResult recall = ragService.recall(question);
        String tables = recall.tables().stream().map(t -> t.tableName())
                .collect(Collectors.joining(", "));
        emit(listener, StageEventVO.of("RAG召回+Schema裁剪",
                "命中知识 " + recall.hits().size() + " 条，注入表：" + tables, elapsed(start), 0));

        String feedback = "";
        int maxRetry = Math.max(properties.pipeline().maxRetry(), 0);
        for (int attempt = 0; attempt <= maxRetry; attempt++) {
            GeneratedSql generated = sqlGenerator.generate(question, recall, feedback);
            long tokens = estimateTokens(question + generated.sql() + generated.reason());
            emit(listener, new StageEventVO("SQL生成",
                    sqlGenerator.name() + "；理由：" + generated.reason(),
                    generated.sql(), null, null, elapsed(start), tokens));
            try {
                String safeSql = sqlGuard.check(generated.sql());
                emit(listener, new StageEventVO("安全护栏", "校验通过（只读/白名单/LIMIT）",
                        safeSql, null, null, elapsed(start), tokens));
                List<Map<String, Object>> rows = execute(request.dataSource(), safeSql);
                List<String> columns = rows.isEmpty() ? List.of()
                        : new ArrayList<>(rows.get(0).keySet());
                StageEventVO result = new StageEventVO("执行结果",
                        "返回 " + rows.size() + " 行", safeSql, columns, rows, elapsed(start), tokens);
                emit(listener, result);
                log.info("提问完成 question={} rows={} elapsedMs={}", question, rows.size(), elapsed(start));
                return result;
            } catch (BizException | DataAccessException e) {
                feedback = e.getMessage();
                log.warn("第{}次生成/执行失败，准备反思重试：{}", attempt + 1, feedback);
                if (attempt == maxRetry) {
                    throw new BizException(ErrorCode.SQL_EXEC_FAILED, "SQL 生成或执行失败：" + feedback);
                }
                emit(listener, StageEventVO.of("反思重试",
                        "报错回喂生成器修正：" + feedback, elapsed(start), tokens));
            }
        }
        throw new BizException(ErrorCode.SQL_EXEC_FAILED, "SQL 生成或执行失败");
    }

    private List<Map<String, Object>> execute(String dataSource, String sql) {
        if (dataSource != null && !dataSource.isBlank()) {
            if (!"demo".equals(dataSource)) {
                throw new BizException(ErrorCode.PARAM_INVALID, "未知数据源：" + dataSource);
            }
            DataSourceContext.set(dataSource);
        }
        try {
            return queryDao.query(sql);
        } finally {
            DataSourceContext.clear();
        }
    }

    private void emit(Consumer<StageEventVO> listener, StageEventVO event) {
        if (listener != null) {
            listener.accept(event);
        }
    }

    private long elapsed(long start) {
        return System.currentTimeMillis() - start;
    }

    /**
     * Token 粗估（中文约 1 字 1 token、英文约 4 字符 1 token），
     * 真实用量以模型返回的 usage 为准，此处用于成本观测兜底。
     *
     * @param text 文本
     * @return 估算 Token 数
     */
    static long estimateTokens(String text) {
        long chinese = text.chars().filter(c -> c >= '一' && c <= '鿿').count();
        return chinese + (text.length() - chinese) / 4;
    }
}

package com.dong.nl2sql.llm;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.dong.nl2sql.common.BizException;
import com.dong.nl2sql.common.ErrorCode;
import com.dong.nl2sql.rag.RagService.RecallResult;
import dev.langchain4j.model.chat.ChatModel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 大模型生成器：基于 LangChain4j ChatModel（OpenAI 兼容接口），
 * 结构化 JSON 输出解析为 {@link GeneratedSql}，解析失败抛出业务异常触发降级/重试。
 *
 * @author 董嘉良
 */
public class LlmSqlGenerator implements SqlGenerator {

    private static final Logger log = LoggerFactory.getLogger(LlmSqlGenerator.class);
    /** 提取 JSON 中 sql 字段。 */
    private static final Pattern SQL_PATTERN =
            Pattern.compile("\"sql\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"");
    /** 提取 JSON 中 reason 字段。 */
    private static final Pattern REASON_PATTERN =
            Pattern.compile("\"reason\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"");

    private final ChatModel chatModel;
    private final PromptBuilder promptBuilder;

    /**
     * 构造大模型生成器。
     *
     * @param chatModel     LangChain4j 对话模型
     * @param promptBuilder Prompt 构造器
     */
    public LlmSqlGenerator(ChatModel chatModel, PromptBuilder promptBuilder) {
        this.chatModel = chatModel;
        this.promptBuilder = promptBuilder;
    }

    @Override
    public GeneratedSql generate(String question, RecallResult recall, String feedback) {
        String prompt = promptBuilder.build(question, recall, feedback);
        String reply;
        try {
            reply = chatModel.chat(prompt);
        } catch (RuntimeException e) {
            log.error("大模型调用失败", e);
            throw new BizException(ErrorCode.LLM_FAILED, "大模型调用失败：" + e.getMessage());
        }
        return parse(reply);
    }

    /**
     * 解析模型的结构化输出，容忍 Markdown 代码块包裹。
     *
     * @param reply 模型回复
     * @return 结构化生成结果
     */
    static GeneratedSql parse(String reply) {
        if (reply == null || reply.isBlank()) {
            throw new BizException(ErrorCode.LLM_FAILED, "大模型返回为空");
        }
        Matcher sqlMatcher = SQL_PATTERN.matcher(reply);
        if (!sqlMatcher.find()) {
            throw new BizException(ErrorCode.LLM_FAILED, "大模型未返回结构化 SQL");
        }
        Matcher reasonMatcher = REASON_PATTERN.matcher(reply);
        String reason = reasonMatcher.find() ? unescape(reasonMatcher.group(1)) : "";
        return new GeneratedSql(unescape(sqlMatcher.group(1)), reason);
    }

    private static String unescape(String text) {
        return text.replace("\\n", " ").replace("\\\"", "\"").trim();
    }

    @Override
    public String name() {
        return "大模型生成器（LangChain4j）";
    }
}

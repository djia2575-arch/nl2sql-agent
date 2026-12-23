package com.dong.nl2sql.controller;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import com.dong.nl2sql.common.Result;
import com.dong.nl2sql.dto.AskRequest;
import com.dong.nl2sql.schema.SchemaRegistry;
import com.dong.nl2sql.service.AskService;
import com.dong.nl2sql.vo.StageEventVO;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * 提问接口 Controller：SSE 流式与同步两种调用方式，参数校验在入口完成。
 *
 * @author 董嘉良
 */
@RestController
@RequestMapping("/api")
public class AskController {

    private static final Logger log = LoggerFactory.getLogger(AskController.class);
    /** SSE 超时毫秒。 */
    private static final long SSE_TIMEOUT_MS = 60_000L;

    private final AskService askService;
    private final SchemaRegistry schemaRegistry;
    /** SSE 异步执行线程池，禁止用 new Thread 裸创建。 */
    private final ExecutorService executor = new java.util.concurrent.ThreadPoolExecutor(
            4, 20, 60L, java.util.concurrent.TimeUnit.SECONDS,
            new java.util.concurrent.ArrayBlockingQueue<>(100),
            runnable -> {
                Thread thread = new Thread(runnable, "nl2sql-sse");
                thread.setDaemon(true);
                return thread;
            },
            new java.util.concurrent.ThreadPoolExecutor.CallerRunsPolicy());

    /**
     * 容器关闭时释放线程池。
     */
    @jakarta.annotation.PreDestroy
    public void shutdown() {
        executor.shutdown();
    }

    /**
     * 构造器注入。
     *
     * @param askService     流水线 Service
     * @param schemaRegistry Schema 注册表
     */
    public AskController(AskService askService, SchemaRegistry schemaRegistry) {
        this.askService = askService;
        this.schemaRegistry = schemaRegistry;
    }

    /**
     * SSE 流式提问：五阶段事件逐条推送。
     *
     * @param request 提问请求
     * @return SSE 发射器
     */
    @PostMapping(value = "/ask", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter askStream(@Valid @RequestBody AskRequest request) {
        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT_MS);
        executor.execute(() -> {
            try {
                askService.ask(request, event -> send(emitter, event));
                emitter.complete();
            } catch (RuntimeException e) {
                log.error("SSE 提问失败", e);
                send(emitter, StageEventVO.of("错误", e.getMessage(), 0, 0));
                emitter.complete();
            }
        });
        return emitter;
    }

    /**
     * 同步提问：一次返回全部阶段事件，便于联调与测试。
     *
     * @param request 提问请求
     * @return 阶段事件列表
     */
    @PostMapping("/ask/sync")
    public Result<List<StageEventVO>> askSync(@Valid @RequestBody AskRequest request) {
        List<StageEventVO> events = new ArrayList<>();
        askService.ask(request, events::add);
        return Result.success(events);
    }

    /**
     * 可查询表结构列表。
     *
     * @return 表结构
     */
    @GetMapping("/schema")
    public Result<List<Map<String, Object>>> schema() {
        List<Map<String, Object>> result = schemaRegistry.all().stream()
                .map(t -> Map.<String, Object>of("table", t.tableName(), "comment", t.comment(),
                        "columns", t.columns()))
                .toList();
        return Result.success(result);
    }

    /**
     * 健康检查。
     *
     * @return 状态
     */
    @GetMapping("/health")
    public Result<Map<String, String>> health() {
        return Result.success(Map.of("status", "UP"));
    }

    private void send(SseEmitter emitter, StageEventVO event) {
        try {
            emitter.send(SseEmitter.event().name("stage").data(event));
        } catch (IOException e) {
            log.warn("SSE 推送失败，客户端可能已断开：{}", e.getMessage());
        }
    }
}

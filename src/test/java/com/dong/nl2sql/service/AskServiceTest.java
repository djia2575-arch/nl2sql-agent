package com.dong.nl2sql.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.ArrayList;
import java.util.List;

import com.dong.nl2sql.dto.AskRequest;
import com.dong.nl2sql.vo.StageEventVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * 流水线集成测试：无大模型 Key 时规则生成器兜底，五阶段事件完整产出。
 *
 * @author 董嘉良
 */
@SpringBootTest
class AskServiceTest {

    @Autowired
    private AskService askService;

    @Test
    @DisplayName("城市销售额全流水线")
    void shouldRunFullPipeline() {
        List<StageEventVO> events = new ArrayList<>();
        StageEventVO result = askService.ask(
                new AskRequest("每个城市的订单销售额是多少", null), events::add);
        assertEquals("执行结果", result.stage());
        assertFalse(result.rows().isEmpty());
        assertEquals("深圳", result.rows().get(0).get("CITY"));
        assertEquals(5, events.size());
    }
}

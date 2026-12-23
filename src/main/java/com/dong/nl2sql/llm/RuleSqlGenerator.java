package com.dong.nl2sql.llm;

import com.dong.nl2sql.rag.RagService.RecallResult;
import org.springframework.stereotype.Component;

/**
 * 规则生成器：无大模型 Key 时的兜底实现，保证系统离线可演示、可测试；
 * 同时作为大模型不可用时的降级路径。
 *
 * @author 董嘉良
 */
@Component
public class RuleSqlGenerator implements SqlGenerator {

    @Override
    public GeneratedSql generate(String question, RecallResult recall, String feedback) {
        String q = question == null ? "" : question;
        if (q.contains("城市") && (q.contains("订单") || q.contains("销售") || q.contains("营收"))) {
            return new GeneratedSql(
                    "SELECT u.city, COUNT(*) AS order_count, SUM(o.amount) AS total_amount "
                            + "FROM orders o JOIN users u ON o.user_id = u.id "
                            + "GROUP BY u.city ORDER BY total_amount DESC LIMIT 100",
                    "城市维度在 users、金额在 orders，关联后按城市聚合");
        }
        if (q.contains("品类") || q.contains("商品")) {
            return new GeneratedSql(
                    "SELECT category, COUNT(*) AS cnt, AVG(price) AS avg_price "
                            + "FROM products GROUP BY category ORDER BY cnt DESC LIMIT 100",
                    "按商品品类聚合数量与均价");
        }
        if (q.contains("用户") && q.contains("城市")) {
            return new GeneratedSql(
                    "SELECT city, COUNT(*) AS user_count FROM users "
                            + "GROUP BY city ORDER BY user_count DESC LIMIT 100",
                    "按城市统计用户数");
        }
        if (q.contains("状态")) {
            return new GeneratedSql(
                    "SELECT status, COUNT(*) AS cnt, SUM(amount) AS total FROM orders "
                            + "GROUP BY status ORDER BY total DESC LIMIT 100",
                    "按订单状态聚合");
        }
        return new GeneratedSql(
                "SELECT COUNT(*) AS order_count, SUM(amount) AS total_amount FROM orders LIMIT 100",
                "未命中特定意图，返回订单汇总；召回表：" + recall.tables().stream()
                        .map(t -> t.tableName()).reduce((a, b) -> a + "," + b).orElse("orders"));
    }

    @Override
    public String name() {
        return "规则生成器（离线兜底）";
    }
}

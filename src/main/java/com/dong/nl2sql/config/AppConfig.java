package com.dong.nl2sql.config;

import java.util.HashMap;
import java.util.Map;

import javax.sql.DataSource;

import com.dong.nl2sql.dao.RoutingDataSource;
import com.dong.nl2sql.llm.LlmSqlGenerator;
import com.dong.nl2sql.llm.PromptBuilder;
import com.dong.nl2sql.llm.RuleSqlGenerator;
import com.dong.nl2sql.llm.SqlGenerator;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/**
 * 应用装配：数据源路由、SQL 生成器选择（有 Key 走大模型，无 Key 规则兜底）。
 *
 * @author 董嘉良
 */
@Configuration
@EnableConfigurationProperties(Nl2SqlProperties.class)
public class AppConfig {

    private static final Logger log = LoggerFactory.getLogger(AppConfig.class);

    /**
     * 路由数据源：默认 H2 演示库；MySQL/PostgreSQL 在配置中补连接串后
     * 按租户 key 注册即可，业务代码不感知。
     *
     * @return 路由数据源
     */
    @Bean
    public DataSource dataSource() {
        DriverManagerDataSource demo = new DriverManagerDataSource();
        demo.setDriverClassName("org.h2.Driver");
        demo.setUrl("jdbc:h2:mem:nl2sql;DB_CLOSE_DELAY=-1;MODE=MySQL");
        demo.setUsername("sa");
        demo.setPassword("");
        Map<Object, Object> targets = new HashMap<>(4);
        targets.put("demo", demo);
        // 生产占位：targets.put("tenant-a", mysqlDataSource(...));
        RoutingDataSource routing = new RoutingDataSource();
        routing.setTargetDataSources(targets);
        routing.setDefaultTargetDataSource(demo);
        routing.afterPropertiesSet();
        return routing;
    }

    /**
     * JDBC 模板。
     *
     * @param dataSource 路由数据源
     * @return JdbcTemplate
     */
    @Bean
    public JdbcTemplate jdbcTemplate(DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }

    /**
     * SQL 生成器：配置了 API Key 时用 LangChain4j 大模型生成器，否则规则兜底。
     *
     * @param properties     配置
     * @param promptBuilder  Prompt 构造器
     * @param ruleGenerator  规则生成器
     * @return 生成器实例
     */
    @Bean
    public SqlGenerator sqlGenerator(Nl2SqlProperties properties, PromptBuilder promptBuilder,
                                     RuleSqlGenerator ruleGenerator) {
        Nl2SqlProperties.Llm llm = properties.llm();
        if (llm == null || llm.apiKey() == null || llm.apiKey().isBlank()) {
            log.warn("未配置大模型 API Key，降级为规则生成器（离线可演示）");
            return ruleGenerator;
        }
        ChatModel chatModel = OpenAiChatModel.builder()
                .apiKey(llm.apiKey())
                .baseUrl(llm.baseUrl())
                .modelName(llm.model())
                .build();
        log.info("使用大模型生成器，model={}", llm.model());
        return new LlmSqlGenerator(chatModel, promptBuilder);
    }
}

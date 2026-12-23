package com.dong.nl2sql.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 提问请求 DTO，参数校验在入口完成，禁止非法参数进入 Service。
 *
 * @param question   用户问题
 * @param dataSource 数据源标识（租户），为空走默认演示库
 * @author 董嘉良
 */
public record AskRequest(
        @NotBlank(message = "问题不能为空")
        @Size(max = 500, message = "问题长度不能超过500字")
        String question,
        String dataSource) {
}

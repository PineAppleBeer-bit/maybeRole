package org.example.maybeRole.entity;

import lombok.Builder;
import lombok.Data;

import java.util.HashMap;
import java.util.Map;

/**
 * 规则执行上下文
 * 包含服务名、接口路径、HTTP 方法、请求参数等信息
 */
@Data
@Builder
public class RuleContext {
    private String serviceName;
    private String apiPath;
    private String httpMethod;
    private Map<String, Object> headers;
    private Map<String, Object> queryParams;
    private Map<String, Object> body;

    public Map<String, Object> getHeaders() {
        if (headers == null) {
            headers = new HashMap<>();
        }
        return headers;
    }

    public Map<String, Object> getQueryParams() {
        if (queryParams == null) {
            queryParams = new HashMap<>();
        }
        return queryParams;
    }

    public Map<String, Object> getBody() {
        if (body == null) {
            body = new HashMap<>();
        }
        return body;
    }
}


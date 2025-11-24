package org.example.maybeRole.entity;

import lombok.Data;

/**
 * 规则作用目标
 * 描述规则生效的服务、接口路径及 HTTP 方法
 */
@Data
public class RuleTarget {
    private Long id;
    private Long ruleId;
    /**
     * 服务名称
     */
    private String serviceName;
    /**
     * 接口路径（支持 Ant/正则）
     */
    private String apiPath;
    /**
     * HTTP 方法
     */
    private String httpMethod;
}


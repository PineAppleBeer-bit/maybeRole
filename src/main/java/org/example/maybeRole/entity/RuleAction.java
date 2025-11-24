package org.example.maybeRole.entity;

import lombok.Data;

/**
 * 规则动作
 * 描述规则命中后的具体操作，如允许、拒绝、打标签、告警等
 */
@Data
public class RuleAction {
    private Long id;
    private Long ruleId;
    /**
     * 动作类型，如 ALLOW、DENY、TAG、ALERT
     */
    private String actionType;
    /**
     * 动作参数，JSON 格式，便于扩展
     */
    private String params;
    /**
     * 动作执行顺序
     */
    private Integer orderNo;
}


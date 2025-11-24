package org.example.maybeRole.entity;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 规则执行结果
 */
@Data
public class RuleEvaluationResult {
    /**
     * 是否命中规则
     */
    private boolean matched;
    /**
     * 被命中的规则ID
     */
    private Long ruleId;
    /**
     * 执行了哪些动作
     */
    private List<String> executedActions = new ArrayList<>();
    /**
     * 规则执行后建议的后续动作，如 allow/deny/tag 等
     */
    private String finalDecision;
    /**
     * 执行耗时（毫秒）
     */
    private long elapsedMs;
    /**
     * 额外附加信息
     */
    private String message;
}


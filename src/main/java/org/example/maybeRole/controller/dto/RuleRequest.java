package org.example.maybeRole.controller.dto;

import lombok.Data;
import org.example.maybeRole.entity.RuleAction;
import org.example.maybeRole.entity.RuleCondition;
import org.example.maybeRole.entity.RuleTarget;

import java.util.List;

/**
 * 规则创建/更新请求 DTO
 */
@Data
public class RuleRequest {
    private Long id;
    private String name;
    private String description;
    private Integer priority;
    private String status;
    private String effectScope;
    private Boolean enabled;
    private List<RuleCondition> conditions;
    private List<RuleAction> actions;
    private List<RuleTarget> targets;
}


package org.example.maybeRole.controller.dto;

import lombok.Data;
import org.example.maybeRole.entity.RuleAction;
import org.example.maybeRole.entity.RuleCondition;
import org.example.maybeRole.entity.RuleTarget;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 规则响应 DTO
 */
@Data
public class RuleResponse {
    private Long id;
    private String name;
    private String description;
    private Integer priority;
    private String status;
    private String effectScope;
    private Boolean enabled;
    private Integer version;
    private String createdBy;
    private LocalDateTime createdAt;
    private String updatedBy;
    private LocalDateTime updatedAt;
    private List<RuleCondition> conditions;
    private List<RuleAction> actions;
    private List<RuleTarget> targets;
}


package org.example.maybeRole.entity;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 规则实体
 * 用于描述规则名称、适用范围、优先级、状态以及关联的条件和动作
 */
@Data
public class Rule {
    private Long id;
    /**
     * 规则名称
     */
    private String name;
    /**
     * 规则描述信息
     */
    private String description;
    /**
     * 优先级，数值越小优先级越高
     */
    private Integer priority;
    /**
     * 规则状态：draft/published/archived
     */
    private String status;
    /**
     * 生效范围：global/service/api
     */
    private String effectScope;
    /**
     * 是否启用
     */
    private Boolean enabled;
    /**
     * 版本号
     */
    private Integer version;
    /**
     * 创建人
     */
    private String createdBy;
    private LocalDateTime createdAt;
    /**
     * 更新人
     */
    private String updatedBy;
    private LocalDateTime updatedAt;

    /**
     * 规则关联的条件列表
     */
    private List<RuleCondition> conditions;

    /**
     * 规则关联的动作列表
     */
    private List<RuleAction> actions;

    /**
     * 规则作用的目标（服务/接口）
     */
    private List<RuleTarget> targets;
}


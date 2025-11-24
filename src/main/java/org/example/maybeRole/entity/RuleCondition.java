package org.example.maybeRole.entity;

import lombok.Data;

/**
 * 规则条件，用于描述单个条件表达式
 */
@Data
public class RuleCondition {
    private Long id;
    private Long ruleId;
    /**
     * 左操作数（如 serviceName、request.method 等）
     */
    private String leftOperand;
    /**
     * 运算符（=、!=、in、regex 等）
     */
    private String operator;
    /**
     * 右操作数
     */
    private String rightOperand;
    /**
     * 值类型（string/number/boolean/json）
     */
    private String valueType;
    /**
     * 条件分组编号，用于实现 AND/OR 组合逻辑
     */
    private Integer groupId;
    /**
     * 组间关系（AND / OR）
     */
    private String groupRelation;
    /**
     * 条件顺序
     */
    private Integer orderNo;
}


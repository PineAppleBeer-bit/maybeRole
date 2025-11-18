package org.example.maybeRole.entity;

import lombok.Data;

/**
 * 参数信息实体类
 * 用于存储接口的请求参数或响应字段的详细信息
 * 
 * @author maybe-role
 */
@Data
public class ParamInfo {
    /**
     * 参数名称
     */
    private String name;
    
    /**
     * 参数类型
     */
    private String type;
    
    /**
     * 参数是否必填
     */
    private boolean required;
    
    /**
     * 参数位置类型
     */
    private String location;
    
    /**
     * 参数格式
     */
    private String format;
    
    /**
     * 参数描述
     * 用于说明参数的用途、取值范围、示例等信息
     */
    private String description;
}
package org.example.maybeRole.entity;

import lombok.Data;

/**
 * 参数信息实体类
 * 用于存储接口的请求参数或响应字段的详细信息
 * 
 * 该类表示API接口中的参数或响应字段的详细信息，
 * 包括名称、类型、是否必填、位置、格式和描述等属性
 * 
 * @author maybe-role
 */
@Data
public class ParamInfo {
    /**
     * 参数名称
     * 
     * 参数或字段的名称，如userId、username等
     */
    private String name;
    
    /**
     * 参数类型
     * 
     * 参数或字段的数据类型，如string、integer、boolean、object等
     */
    private String type;
    
    /**
     * 参数是否必填
     * 
     * 标识该参数或字段是否为必填项，true表示必填，false表示可选
     */
    private boolean required;
    
    /**
     * 参数位置类型
     * 
     * 参数的位置类型，包括：
     * - query：查询参数
     * - path：路径参数
     * - header：请求头参数
     * - body：请求体参数
     * - response：响应字段
     */
    private String location;
    
    /**
     * 参数格式
     * 
     * 参数或字段的格式信息，如int32、int64、date-time等，
     * 用于进一步描述参数的格式要求
     */
    private String format;
    
    /**
     * 参数描述
     * 用于说明参数的用途、取值范围、示例等信息
     * 
     * 参数或字段的详细描述信息，包括用途说明、取值范围、
     * 使用示例等，便于接口调用方理解和使用
     */
    private String description;
}
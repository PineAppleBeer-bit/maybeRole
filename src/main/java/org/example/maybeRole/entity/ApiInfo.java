package org.example.maybeRole.entity;

import lombok.Data;

import java.util.List;

/**
 * API接口信息实体类
 * 用于存储单个接口的完整元数据信息，包括路径、方法、参数、响应等
 * 
 * 该类表示一个API接口的完整信息，包括所属服务、请求路径、HTTP方法、
 * 请求参数列表和响应字段列表等，是系统中的核心数据结构之一
 * 
 * @author maybe-role
 */
@Data
public class ApiInfo {
    /**
     * 所属服务名称
     * 用于标识该接口属于哪个微服务（如order-service、user-service等）
     */
    private String serviceName;
    
    /**
     * 接口路径
     * RESTful接口的路径，如：/api/users、/api/orders/{id}等
     * 支持路径变量，如{id}、{userId}等
     */
    private String path;
    
    /**
     * HTTP请求方法
     * 支持标准HTTP方法：GET、POST、PUT、DELETE、PATCH等
     */
    private String method;
    
    /**
     * 请求参数列表
     * 包含所有请求参数信息，包括：
     * - Query参数（查询参数）
     * - Path参数（路径参数）
     * - Header参数（请求头参数）
     * - Body参数（请求体参数）
     */
    private List<ParamInfo> requestParams;
    
    /**
     * 响应字段列表
     * 包含接口返回的响应数据结构中的字段信息
     * 主要用于了解接口返回的数据结构，便于接口文档生成和调用方理解
     */
    private List<ParamInfo> responseFields;
}
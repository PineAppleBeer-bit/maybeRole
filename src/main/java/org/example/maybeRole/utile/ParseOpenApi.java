package org.example.maybeRole.utile;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.parameters.RequestBody;
import io.swagger.v3.oas.models.responses.ApiResponse;
import org.example.maybeRole.entity.ApiInfo;
import org.example.maybeRole.entity.ParamInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * OpenAPI规范解析工具类
 * 用于将OpenAPI（Swagger）规范解析为内部的ApiInfo对象列表
 * 
 * 该工具类负责解析从各微服务获取的OpenAPI/Swagger文档，将其转换为统一的内部数据结构
 * 便于系统统一管理和使用各服务的API信息
 * 
 * @author maybe-role
 */
public class ParseOpenApi {
    
    /**
     * 解析OpenAPI规范，提取所有接口信息
     * 
     * 该方法遍历OpenAPI文档中的所有路径和HTTP方法，将每个接口的详细信息
     * （包括路径、方法、参数、响应等）提取并封装为ApiInfo对象列表
     * 
     * @param openApi OpenAPI对象，包含完整的API规范信息
     * @param serviceName 服务名称，用于标识接口所属的服务
     * @return 解析后的ApiInfo列表，包含所有接口的详细信息
     */
    public List<ApiInfo> parseOpenApi(OpenAPI openApi, String serviceName) {
        // 参数校验：检查OpenAPI对象是否为空
        if (openApi == null || openApi.getPaths() == null) {
            return new ArrayList<>();
        }
        List<ApiInfo> apiInfos = new ArrayList<>();
        // 遍历所有接口路径（如 /api/users, /api/orders 等）
        openApi.getPaths().forEach((path, pathItem) -> {
            // 检查路径项是否为空
            if (pathItem == null) {
                return;
            }
            
            // 遍历路径下的所有HTTP方法（GET、POST、PUT、DELETE等）
            pathItem.readOperationsMap().forEach((httpMethod, operation) -> {
                // 检查操作对象是否为空
                if (operation == null) {
                    return;
                }
                
                // 创建ApiInfo对象，存储单个接口的元数据信息
                ApiInfo apiInfo = new ApiInfo();
                apiInfo.setServiceName(serviceName);
                apiInfo.setPath(path);
                apiInfo.setMethod(httpMethod.name());
                
                // 解析请求参数：包括Query参数、Path参数、Header参数
                List<ParamInfo> params = parseParameters(operation);
                
                // 解析请求体参数（RequestBody）：主要用于POST、PUT等方法的请求体
                List<ParamInfo> requestBodyParams = parseRequestBody(operation);
                
                // 合并所有请求参数
                params.addAll(requestBodyParams);
                apiInfo.setRequestParams(params);
                
                // 解析响应结构：提取响应中的字段信息
                List<ParamInfo> responseFields = parseResponse(operation);
                apiInfo.setResponseFields(responseFields);
                
                apiInfos.add(apiInfo);
            });
        });
        
        return apiInfos;
    }
    
    /**
     * 解析接口的请求参数
     * 包括Query参数（查询参数）、Path参数（路径参数）、Header参数（请求头参数）
     * 
     * @param operation 接口操作对象
     * @return 参数信息列表
     */
    private List<ParamInfo> parseParameters(Operation operation) {
        List<ParamInfo> params = new ArrayList<>();
        
        // 检查是否存在参数列表
        if (operation.getParameters() == null || operation.getParameters().isEmpty()) {
            return params;
        }
        
        // 遍历所有参数
        for (Parameter param : operation.getParameters()) {
            if (param == null) {
                continue;
            }
            
            ParamInfo paramInfo = new ParamInfo();
            
            // 设置参数名称
            paramInfo.setName(param.getName() != null ? param.getName() : "");
            
            // 设置参数位置类型：query（查询参数）、path（路径参数）、header（请求头参数）
            String in = param.getIn() != null ? param.getIn() : "query";
            paramInfo.setLocation(in);
            
            // 设置参数是否必填
            paramInfo.setRequired(param.getRequired() != null && param.getRequired());
            
            // 解析参数类型和格式
            if (param.getSchema() != null) {
                paramInfo.setType(extractTypeFromSchema(param.getSchema()));
                paramInfo.setFormat(param.getSchema().getFormat());
            } else {
                paramInfo.setType("string"); // 默认类型为string
            }
            
            // 设置参数描述
            paramInfo.setDescription(param.getDescription());
            
            params.add(paramInfo);
        }
        
        return params;
    }
    
    /**
     * 解析请求体参数（RequestBody）
     * 主要用于POST、PUT、PATCH等方法的请求体，支持JSON、Form-data等格式
     * 
     * @param operation 接口操作对象
     * @return 请求体参数信息列表
     */
    private List<ParamInfo> parseRequestBody(Operation operation) {
        List<ParamInfo> params = new ArrayList<>();
        
        // 检查是否存在请求体
        RequestBody requestBody = operation.getRequestBody();
        if (requestBody == null) {
            return params;
        }
        
        // 获取请求体的内容类型（如application/json、application/x-www-form-urlencoded等）
        Content content = requestBody.getContent();
        if (content == null || content.isEmpty()) {
            return params;
        }
        
        // 遍历所有内容类型（通常为application/json）
        for (Map.Entry<String, MediaType> entry : content.entrySet()) {
            MediaType mediaType = entry.getValue();
            if (mediaType == null || mediaType.getSchema() == null) {
                continue;
            }
            
            // 解析请求体的Schema结构
            Schema<?> schema = mediaType.getSchema();
            
            // 如果Schema是对象类型，解析其属性
            if ("object".equals(schema.getType()) && schema.getProperties() != null) {
                // 遍历对象的所有属性
                @SuppressWarnings("unchecked")
                Map<String, Schema<?>> properties = (Map<String, Schema<?>>) (Map<?, ?>) schema.getProperties();
                for (Map.Entry<String, Schema<?>> propertyEntry : properties.entrySet()) {
                    String propertyName = propertyEntry.getKey();
                    Schema<?> propertySchema = propertyEntry.getValue();
                    
                    ParamInfo paramInfo = new ParamInfo();
                    paramInfo.setName(propertyName);
                    paramInfo.setLocation("body"); // 标识为请求体参数
                    
                    // 检查是否必填（通过required字段或required列表）
                    boolean isRequired = false;
                    if (schema.getRequired() != null) {
                        isRequired = schema.getRequired().contains(propertyName);
                    }
                    paramInfo.setRequired(isRequired);
                    
                    // 设置参数类型和格式
                    paramInfo.setType(extractTypeFromSchema(propertySchema));
                    paramInfo.setFormat(propertySchema.getFormat());
                    
                    // 设置参数描述
                    paramInfo.setDescription(propertySchema.getDescription());
                    
                    params.add(paramInfo);
                }
            } else {
                // 如果Schema是简单类型，直接创建单个参数
                ParamInfo paramInfo = new ParamInfo();
                paramInfo.setName("body");
                paramInfo.setLocation("body");
                paramInfo.setRequired(requestBody.getRequired() != null && requestBody.getRequired());
                paramInfo.setType(extractTypeFromSchema(schema));
                paramInfo.setFormat(schema.getFormat());
                paramInfo.setDescription(requestBody.getDescription());
                params.add(paramInfo);
            }
        }
        
        return params;
    }
    
    /**
     * 解析接口的响应结构
     * 提取响应中的字段信息，主要用于了解接口返回的数据结构
     * 
     * @param operation 接口操作对象
     * @return 响应字段信息列表
     */
    private List<ParamInfo> parseResponse(Operation operation) {
        List<ParamInfo> responseFields = new ArrayList<>();
        
        // 检查是否存在响应定义
        if (operation.getResponses() == null || operation.getResponses().isEmpty()) {
            return responseFields;
        }
        
        // 优先解析200状态码的响应（成功响应）
        ApiResponse successResponse = operation.getResponses().get("200");
        if (successResponse == null) {
            // 如果没有200响应，尝试查找其他2xx响应
            successResponse = operation.getResponses().entrySet().stream()
                    .filter(entry -> entry.getKey().startsWith("2"))
                    .map(Map.Entry::getValue)
                    .findFirst()
                    .orElse(null);
        }
        
        if (successResponse == null) {
            return responseFields;
        }
        
        // 获取响应内容
        Content content = successResponse.getContent();
        if (content == null || content.isEmpty()) {
            return responseFields;
        }
        
        // 遍历响应内容类型（通常为application/json）
        for (Map.Entry<String, MediaType> entry : content.entrySet()) {
            MediaType mediaType = entry.getValue();
            if (mediaType == null || mediaType.getSchema() == null) {
                continue;
            }
            
            Schema<?> schema = mediaType.getSchema();
            
            // 解析响应Schema的属性
            if ("object".equals(schema.getType()) && schema.getProperties() != null) {
                // 遍历对象的所有属性
                @SuppressWarnings("unchecked")
                Map<String, Schema<?>> properties = (Map<String, Schema<?>>) (Map<?, ?>) schema.getProperties();
                for (Map.Entry<String, Schema<?>> propertyEntry : properties.entrySet()) {
                    String propertyName = propertyEntry.getKey();
                    Schema<?> propertySchema = propertyEntry.getValue();
                    
                    ParamInfo fieldInfo = new ParamInfo();
                    fieldInfo.setName(propertyName);
                    fieldInfo.setLocation("response"); // 标识为响应字段
                    fieldInfo.setRequired(false); // 响应字段通常不标记必填
                    fieldInfo.setType(extractTypeFromSchema(propertySchema));
                    fieldInfo.setFormat(propertySchema.getFormat());
                    fieldInfo.setDescription(propertySchema.getDescription());
                    
                    responseFields.add(fieldInfo);
                }
            } else if ("array".equals(schema.getType())) {
                // 如果是数组类型，解析数组元素的Schema
                Schema<?> itemsSchema = (Schema<?>) schema.getItems();
                if (itemsSchema != null) {
                    ParamInfo fieldInfo = new ParamInfo();
                    fieldInfo.setName("items");
                    fieldInfo.setLocation("response");
                    fieldInfo.setRequired(false);
                    fieldInfo.setType("array<" + extractTypeFromSchema(itemsSchema) + ">");
                    fieldInfo.setDescription(schema.getDescription());
                    responseFields.add(fieldInfo);
                }
            } else {
                // 简单类型响应
                ParamInfo fieldInfo = new ParamInfo();
                fieldInfo.setName("response");
                fieldInfo.setLocation("response");
                fieldInfo.setRequired(false);
                fieldInfo.setType(extractTypeFromSchema(schema));
                fieldInfo.setFormat(schema.getFormat());
                fieldInfo.setDescription(schema.getDescription());
                responseFields.add(fieldInfo);
            }
        }
        
        return responseFields;
    }
    
    /**
     * 从Schema中提取类型信息
     * 支持基本类型（string、integer、number、boolean等）和复杂类型（object、array）
     * 
     * @param schema Schema对象
     * @return 类型字符串
     */
    private String extractTypeFromSchema(Schema<?> schema) {
        if (schema == null) {
            return "string"; // 默认类型
        }
        
        // 获取Schema类型
        String type = schema.getType();
        if (type != null) {
            return type;
        }
        
        // 如果类型为空，尝试从format推断
        String format = schema.getFormat();
        if (format != null) {
            // 根据format推断类型
            switch (format) {
                case "int32":
                case "int64":
                    return "integer";
                case "float":
                case "double":
                    return "number";
                case "date":
                case "date-time":
                    return "string";
                default:
                    return "string";
            }
        }
        
        // 如果都没有，返回默认类型
        return "string";
    }
}
package org.example.maybeRole.controller;

import org.example.maybeRole.Service.ApiMetadataService;
import org.example.maybeRole.entity.ApiInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 服务发现控制器
 * 提供RESTful接口，用于查询服务注册中心中的服务信息和API元数据缓存管理
 * 
 * 该控制器提供了一系列RESTful接口，用于：
 * 1. 查询服务注册中心中的服务列表和实例信息
 * 2. 获取服务的API元数据信息
 * 3. 管理API元数据缓存（刷新、查看统计信息等）
 * 
 * @author maybe-role
 */
@RestController
@RequestMapping("/api/discovery")
public class ServiceDiscoveryController {
    
    private static final Logger logger = LoggerFactory.getLogger(ServiceDiscoveryController.class);
    
    private final DiscoveryClient discoveryClient;
    private final ApiMetadataService apiMetadataService;

    /**
     * 构造函数，注入必要的依赖
     * 
     * @param discoveryClient 服务发现客户端，用于查询注册中心中的服务信息
     * @param apiMetadataService API元数据服务，用于缓存管理
     */
    public ServiceDiscoveryController(DiscoveryClient discoveryClient, 
                                     ApiMetadataService apiMetadataService) {
        this.discoveryClient = discoveryClient;
        this.apiMetadataService = apiMetadataService;
    }

    /**
     * 获取所有注册的服务名称列表
     * 
     * 接口说明：
     * - 路径：GET /api/discovery/services
     * - 功能：查询服务注册中心中所有已注册的服务名称
     * - 返回：服务名称列表，如：["order-service", "user-service", "payment-service"]
     * 
     * @return 服务名称列表，如果注册中心为空则返回空列表
     */
    @GetMapping("/services")
    public ResponseEntity<List<String>> getAllServices() {
        logger.info("请求获取所有服务列表");
        
        try {
            // 从服务注册中心获取所有服务名（如order-service、user-service等）
            List<String> services = discoveryClient.getServices();
            
            if (services == null) {
                logger.warn("服务列表为空");
                return ResponseEntity.ok(Collections.emptyList()); // 返回空列表
            }
            
            logger.info("成功获取{}个服务：{}", services.size(), services);
            return ResponseEntity.ok(services);
            
        } catch (Exception e) {
            logger.error("获取服务列表时发生异常", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * 获取指定服务的所有实例信息
     * 
     * 接口说明：
     * - 路径：GET /api/discovery/services/{serviceName}/instances
     * - 功能：查询指定服务的所有实例信息
     * - 返回：服务实例列表，包含IP、端口、元数据等信息
     * 
     * @param serviceName 服务名称，路径变量，如：order-service
     * @return 服务实例列表，如果服务不存在或无实例则返回空列表
     */
    @GetMapping("/services/{serviceName}/instances")
    public ResponseEntity<List<ServiceInstance>> getServiceInstances(@PathVariable String serviceName) {
        logger.info("请求获取服务[{}]的实例信息", serviceName);
        
        // 参数校验：检查服务名称是否为空
        if (serviceName == null || serviceName.trim().isEmpty()) {
            logger.warn("服务名称为空");
            return ResponseEntity.badRequest().build();
        }
        
        try {
            // 从服务注册中心获取指定服务的所有实例
            List<ServiceInstance> instances = discoveryClient.getInstances(serviceName);
            
            if (instances == null || instances.isEmpty()) {
                logger.warn("服务[{}]无可用实例", serviceName);
                return ResponseEntity.ok(Collections.emptyList()); // 返回空列表
            }
            
            logger.info("服务[{}]共有{}个实例", serviceName, instances.size());
            return ResponseEntity.ok(instances);
            
        } catch (Exception e) {
            logger.error("获取服务[{}]的实例信息时发生异常", serviceName, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    
    /**
     * 获取服务实例的详细信息（包含统计信息）
     * 
     * 接口说明：
     * - 路径：GET /api/discovery/services/{serviceName}/info
     * - 功能：获取指定服务的详细信息，包括实例数量、实例列表等
     * - 返回：包含服务信息的Map对象
     * 
     * @param serviceName 服务名称，路径变量
     * @return 服务详细信息，包含实例数量、实例列表等
     */
    @GetMapping("/services/{serviceName}/info")
    public ResponseEntity<Map<String, Object>> getServiceInfo(@PathVariable String serviceName) {
        logger.info("请求获取服务[{}]的详细信息", serviceName);
        
        // 参数校验
        if (serviceName == null || serviceName.trim().isEmpty()) {
            logger.warn("服务名称为空");
            return ResponseEntity.badRequest().build();
        }
        
        try {
            // 获取服务实例列表
            List<ServiceInstance> instances = discoveryClient.getInstances(serviceName);
            
            // 构建返回信息
            Map<String, Object> info = new HashMap<>();
            info.put("serviceName", serviceName);
            info.put("instanceCount", instances != null ? instances.size() : 0);
            info.put("instances", instances != null ? instances : Collections.emptyList());
            info.put("available", instances != null && !instances.isEmpty());
            
            logger.info("成功获取服务[{}]的详细信息，实例数量：{}", serviceName, info.get("instanceCount"));
            return ResponseEntity.ok(info);
            
        } catch (Exception e) {
            logger.error("获取服务[{}]的详细信息时发生异常", serviceName, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * 获取指定服务的接口元数据信息
     *
     * 接口说明：
     * - 路径：GET /api/discovery/services/{serviceName}/apis
     * - 功能：获取指定服务的所有接口信息及其参数、响应结构
     * - 返回：接口信息列表
     *
     * @param serviceName 服务名称
     * @return 指定服务的接口信息列表
     */
    @GetMapping("/services/{serviceName}/apis")
    public ResponseEntity<?> getServiceApis(@PathVariable String serviceName) {
        logger.info("请求获取服务[{}]的接口元数据", serviceName);

        if (serviceName == null || serviceName.trim().isEmpty()) {
            logger.warn("服务名称为空");
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "服务名称不能为空");
            return ResponseEntity.badRequest().body(error);
        }

        try {
            List<ApiInfo> apiInfos = apiMetadataService.getServiceApiInfos(serviceName);
            logger.info("成功获取服务[{}]的接口元数据，共{}个接口", serviceName, apiInfos.size());
            return ResponseEntity.ok(apiInfos);
        } catch (IllegalArgumentException e) {
            logger.warn("获取服务[{}]接口元数据时参数错误：{}", serviceName, e.getMessage());
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(error);
        } catch (Exception e) {
            logger.error("获取服务[{}]接口元数据时发生异常", serviceName, e);
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "获取接口元数据时发生异常：" + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }
    
    /**
     * 刷新指定服务的API元数据缓存
     * 
     * 接口说明：
     * - 路径：POST /api/discovery/cache/refresh/{serviceName}
     * - 功能：清除指定服务的缓存数据，下次获取时会重新从服务注册中心加载
     * - 返回：操作结果信息
     * 
     * @param serviceName 服务名称，路径变量
     * @return 操作结果，包含是否成功等信息
     */
    @PostMapping("/cache/refresh/{serviceName}")
    public ResponseEntity<Map<String, Object>> refreshServiceCache(@PathVariable String serviceName) {
        logger.info("请求刷新服务[{}]的API元数据缓存", serviceName);
        
        // 参数校验
        if (serviceName == null || serviceName.trim().isEmpty()) {
            logger.warn("服务名称为空");
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "服务名称不能为空");
            return ResponseEntity.badRequest().body(error);
        }
        
        try {
            // 刷新指定服务的缓存
            boolean success = apiMetadataService.refreshServiceCache(serviceName);
            
            Map<String, Object> result = new HashMap<>();
            result.put("success", success);
            result.put("serviceName", serviceName);
            result.put("message", success ? "缓存刷新成功" : "缓存中不存在该服务的数据");
            
            logger.info("服务[{}]的缓存刷新{}", serviceName, success ? "成功" : "失败（缓存中不存在）");
            return ResponseEntity.ok(result);
            
        } catch (Exception e) {
            logger.error("刷新服务[{}]的缓存时发生异常", serviceName, e);
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "刷新缓存时发生异常：" + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }
    
    /**
     * 刷新所有服务的API元数据缓存
     * 
     * 接口说明：
     * - 路径：POST /api/discovery/cache/refresh/all
     * - 功能：清除所有服务的缓存数据
     * - 返回：操作结果信息
     * 
     * @return 操作结果，包含是否成功等信息
     */
    @PostMapping("/cache/refresh/all")
    public ResponseEntity<Map<String, Object>> refreshAllCache() {
        logger.info("请求刷新所有服务的API元数据缓存");
        
        try {
            // 刷新所有服务的缓存
            apiMetadataService.refreshAllCache();
            
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("message", "所有服务的缓存已刷新");
            
            logger.info("所有服务的缓存刷新成功");
            return ResponseEntity.ok(result);
            
        } catch (Exception e) {
            logger.error("刷新所有服务的缓存时发生异常", e);
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "刷新缓存时发生异常：" + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }
    
    /**
     * 获取缓存统计信息
     * 
     * 接口说明：
     * - 路径：GET /api/discovery/cache/stats
     * - 功能：获取当前缓存的统计信息，包括缓存大小、使用率等
     * - 返回：缓存统计信息
     * 
     * @return 缓存统计信息，包含当前大小、最大大小、使用率等
     */
    @GetMapping("/cache/stats")
    public ResponseEntity<Map<String, Object>> getCacheStats() {
        logger.info("请求获取缓存统计信息");
        
        try {
            // 获取缓存统计信息
            Map<String, Object> stats = apiMetadataService.getCacheStats();
            
            logger.info("成功获取缓存统计信息：{}", stats);
            return ResponseEntity.ok(stats);
            
        } catch (Exception e) {
            logger.error("获取缓存统计信息时发生异常", e);
            Map<String, Object> error = new HashMap<>();
            error.put("error", "获取缓存统计信息时发生异常：" + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }
}
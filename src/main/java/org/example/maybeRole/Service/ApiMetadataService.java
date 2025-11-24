package org.example.maybeRole.Service;

import io.swagger.v3.oas.models.OpenAPI;
import lombok.extern.slf4j.Slf4j;
import org.example.maybeRole.config.MaybeRoleSecurityProperties;
import org.example.maybeRole.entity.RuleContext;
import org.example.maybeRole.entity.RuleEvaluationResult;
import org.example.maybeRole.entity.ApiInfo;
import org.example.maybeRole.utile.ParseOpenApi;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.*;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * API元数据服务类
 * 负责从服务注册中心发现服务实例，并获取服务的OpenAPI规范文档
 * 集成本地缓存功能，提高查询性能
 * 
 * @author maybe-role
 */
@Service
@Slf4j
public class ApiMetadataService {
    
    private static final Logger logger = LoggerFactory.getLogger(ApiMetadataService.class);
    
    /**
     * 默认的Swagger文档路径
     * SpringDoc OpenAPI默认路径为/v3/api-docs
     */
    private static final String DEFAULT_SWAGGER_PATH = "/v3/api-docs";
    
    /**
     * 连接超时时间（毫秒）
     * 注意：实际使用时需要在RestTemplate配置中设置超时时间
     * 这里定义常量用于后续配置参考
     */
    @SuppressWarnings("unused")
    private static final int CONNECTION_TIMEOUT = 5000;
    
    /**
     * 读取超时时间（毫秒）
     * 注意：实际使用时需要在RestTemplate配置中设置超时时间
     * 这里定义常量用于后续配置参考
     */
    @SuppressWarnings("unused")
    private static final int READ_TIMEOUT = 10000;
    
    private final RestTemplate restTemplate;
    private final DiscoveryClient discoveryClient;
    private final ParseOpenApi parseOpenApi;
    private final ApiMetadataCacheService cacheService;
    private final MaybeRoleSecurityProperties securityProperties;
    private final MaybeRoleOAuth2TokenProvider tokenProvider;
    private final RuleEngine ruleEngine;

    /**
     * 构造函数，注入必要的依赖
     * 
     * @param restTemplate RestTemplate实例，用于HTTP请求
     * @param discoveryClient DiscoveryClient实例，用于服务发现
     * @param parseOpenApi OpenAPI解析工具类实例
     * @param cacheService 缓存服务实例，用于本地缓存管理
     * @param securityProperties 安全配置属性
     * @param tokenProvider OAuth2令牌提供者
     */
    public ApiMetadataService(RestTemplate restTemplate, 
                              DiscoveryClient discoveryClient,
                              ParseOpenApi parseOpenApi,
                              ApiMetadataCacheService cacheService,
                              MaybeRoleSecurityProperties securityProperties,
                              MaybeRoleOAuth2TokenProvider tokenProvider,
                              RuleEngine ruleEngine) {
        this.restTemplate = restTemplate;
        this.discoveryClient = discoveryClient;
        this.parseOpenApi = parseOpenApi;
        this.cacheService = cacheService;
        this.securityProperties = securityProperties;
        this.tokenProvider = tokenProvider;
        this.ruleEngine = ruleEngine;
    }

    /**
     * 获取指定服务的接口元数据（从Swagger/OpenAPI接口）
     * 
     * 流程说明：
     * 1. 从服务注册中心获取服务的所有实例
     * 2. 选择健康的实例（优先选择健康状态良好的实例）
     * 3. 调用该实例的OpenAPI文档接口（/v3/api-docs）
     * 4. 解析并返回OpenAPI对象
     * 
     * @param serviceName 服务名称，如：order-service、user-service等
     * @return OpenAPI对象，包含完整的API规范信息
     * @throws RuntimeException 当服务无可用实例、无法获取API文档等异常情况时抛出
     */
    public OpenAPI getServiceApiMetadata(String serviceName) {
        // 参数校验：检查服务名称是否为空
        if (serviceName == null || serviceName.trim().isEmpty()) {
            throw new IllegalArgumentException("服务名称不能为空");
        }

        RuleEvaluationResult ruleResult = applyRules(serviceName, DEFAULT_SWAGGER_PATH, "GET");
        if (ruleResult.isMatched() && "DENY".equalsIgnoreCase(ruleResult.getFinalDecision())) {
            throw new RuntimeException("访问被规则引擎拒绝：" + ruleResult.getMessage());
        }
        
        logger.info("开始获取服务[{}]的API元数据", serviceName);
        
        // 1. 从服务注册中心获取服务的所有实例
        List<ServiceInstance> instances = discoveryClient.getInstances(serviceName);
        
        // 检查是否有可用实例
        if (instances == null || instances.isEmpty()) {
            String errorMsg = String.format("服务[%s]无可用实例", serviceName);
            logger.error(errorMsg);
            throw new RuntimeException(errorMsg);
        }
        
        logger.info("服务[{}]共有{}个实例", serviceName, instances.size());
        
        // 2. 选择健康的实例（优先选择健康状态良好的实例）
        ServiceInstance instance = selectHealthyInstance(instances);
        
        if (instance == null) {
            String errorMsg = String.format("服务[%s]无健康的实例可用", serviceName);
            logger.error(errorMsg);
            throw new RuntimeException(errorMsg);
        }
        
        logger.info("选择实例：{}:{}", instance.getHost(), instance.getPort());
        
        // 3. 构建服务的基础URL
        String baseUrl = buildBaseUrl(instance);
        
        // 4. 调用该实例的OpenAPI文档接口
        String swaggerUrl = baseUrl + DEFAULT_SWAGGER_PATH;
        logger.info("请求OpenAPI文档：{}", swaggerUrl);
        
        try {
            HttpEntity<Void> httpEntity = new HttpEntity<>(buildSecurityHeaders());
            ResponseEntity<OpenAPI> response = restTemplate.exchange(
                    swaggerUrl,
                    HttpMethod.GET,
                    httpEntity,
                    OpenAPI.class // SpringDoc提供的OpenAPI对象，自动解析JSON
            );
            
            // 检查响应状态
            if (response.getStatusCode() != HttpStatus.OK || response.getBody() == null) {
                String errorMsg = String.format("获取服务[%s]的API文档失败，响应状态：%s", 
                        serviceName, response.getStatusCode());
                logger.error(errorMsg);
                throw new RuntimeException(errorMsg);
            }
            
            logger.info("成功获取服务[{}]的API元数据", serviceName);
            return response.getBody();
            
        } catch (HttpClientErrorException e) {
            // 客户端错误（4xx）：如404、401等
            String errorMsg = String.format("获取服务[%s]的API文档失败，客户端错误：%s - %s", 
                    serviceName, e.getStatusCode(), e.getMessage());
            logger.error(errorMsg, e);
            throw new RuntimeException(errorMsg, e);
            
        } catch (HttpServerErrorException e) {
            // 服务器错误（5xx）：如500、503等
            String errorMsg = String.format("获取服务[%s]的API文档失败，服务器错误：%s - %s", 
                    serviceName, e.getStatusCode(), e.getMessage());
            logger.error(errorMsg, e);
            throw new RuntimeException(errorMsg, e);
            
        } catch (ResourceAccessException e) {
            // 资源访问异常：如连接超时、网络不可达等
            String errorMsg = String.format("无法连接到服务[%s]实例[%s:%s]，请检查网络连接或服务状态", 
                    serviceName, instance.getHost(), instance.getPort());
            logger.error(errorMsg, e);
            throw new RuntimeException(errorMsg, e);
            
        } catch (RestClientException e) {
            // 其他RestTemplate异常
            String errorMsg = String.format("获取服务[%s]的API文档时发生异常：%s", 
                    serviceName, e.getMessage());
            logger.error(errorMsg, e);
            throw new RuntimeException(errorMsg, e);
        }
    }
    
    /**
     * 选择健康的服务实例
     * 优先选择健康状态良好的实例，如果所有实例都健康，则选择第一个
     * 
     * 注意：这里简化处理，实际生产环境中应该：
     * 1. 检查实例的健康状态（通过健康检查端点）
     * 2. 考虑负载均衡（轮询、随机、最少连接等）
     * 3. 实现实例的故障转移机制
     * 
     * @param instances 服务实例列表
     * @return 选中的健康实例，如果没有健康实例则返回null
     */
    private ServiceInstance selectHealthyInstance(List<ServiceInstance> instances) {
        if (instances == null || instances.isEmpty()) {
            return null;
        }
        
        // 过滤出健康的实例（这里简化处理，假设所有实例都是健康的）
        // 实际应该通过健康检查端点验证实例状态
        List<ServiceInstance> healthyInstances = instances.stream()
                .filter(instance -> {
                    // 这里可以添加健康检查逻辑
                    // 例如：调用 /actuator/health 端点检查实例健康状态
                    // 目前简化处理，假设所有实例都是健康的
                    return instance != null && instance.getHost() != null && instance.getPort() > 0;
                })
                .collect(Collectors.toList());
        
        if (healthyInstances.isEmpty()) {
            logger.warn("没有找到健康的实例，使用第一个实例");
            return instances.get(0);
        }
        
        // 优先选择第一个健康的实例
        // 实际生产环境可以实现负载均衡算法（轮询、随机、最少连接等）
        return healthyInstances.get(0);
    }
    
    /**
     * 构建服务实例的基础URL
     * 格式：http://host:port
     * 
     * @param instance 服务实例对象
     * @return 基础URL字符串
     */
    private String buildBaseUrl(ServiceInstance instance) {
        if (instance == null) {
            throw new IllegalArgumentException("服务实例不能为空");
        }
        
        String host = instance.getHost();
        if (!StringUtils.hasText(host)) {
            throw new IllegalArgumentException("服务实例Host不能为空");
        }
        int port = instance.getPort();
        
        // 检查是否使用HTTPS（通过metadata或scheme判断）
        String scheme = instance.getScheme() != null ? instance.getScheme() : "http";
        
        return String.format("%s://%s:%d", scheme, host, port);
    }

    /**
     * 构建访问下游服务时需要的请求头
     * <p>
     * 优先写入 maybe-role 自定义的共享密钥，其次尝试从 OAuth2 TokenProvider
     * 获取 access token 并写入 Authorization 头，确保兼容同时开启密钥互通和
     * OAuth 保护的服务。
     *
     * @return HttpHeaders 包含必要认证信息的请求头
     */
    @NonNull
    private HttpHeaders buildSecurityHeaders() {
        HttpHeaders headers = new HttpHeaders();
        if (securityProperties != null
                && securityProperties.isEnabled()
                && StringUtils.hasText(securityProperties.getSharedKey())) {
            String headerName = StringUtils.hasText(securityProperties.getHeaderName())
                    ? securityProperties.getHeaderName()
                    : "X-Role-Access-Key";
            String sharedKey = securityProperties.getSharedKey();
            headers.add(Objects.requireNonNull(headerName, "headerName"),
                    Objects.requireNonNull(sharedKey, "sharedKey"));
        }

        if (tokenProvider != null) {
            String accessToken = tokenProvider.getAccessToken();
            if (StringUtils.hasText(accessToken)) {
                headers.add(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken);
            }
        }
        log.info("Authorization header = {}", headers.getFirst(HttpHeaders.AUTHORIZATION));
        return headers;
    }
    
    /**
     * 核心方法：同步指定服务的接口元数据（获取→解析→存储到本地缓存）
     * 
     * 流程说明：
     * 1. 从服务注册中心获取服务的OpenAPI原始元数据
     * 2. 解析OpenAPI为ApiInfo列表
     * 3. 存储到本地缓存中
     * 
     * @param serviceName 服务名称，如：order-service、user-service等
     * @return 解析后的API信息列表
     * @throws RuntimeException 当获取或解析失败时抛出
     */
    public List<ApiInfo> syncServiceApiMetadata(String serviceName) {
        // 参数校验
        if (serviceName == null || serviceName.trim().isEmpty()) {
            throw new IllegalArgumentException("服务名称不能为空");
        }
        
        logger.info("开始同步服务[{}]的API元数据", serviceName);
        
        // 1. 获取服务的OpenAPI原始元数据
        OpenAPI openAPI = getServiceApiMetadata(serviceName);
        if (openAPI == null) {
            String errorMsg = "获取服务[" + serviceName + "]元数据失败";
            logger.error(errorMsg);
            throw new RuntimeException(errorMsg);
        }

        // 2. 调用parseOpenApi解析为规则引擎需要的ApiInfo列表
        List<ApiInfo> apiInfos = parseOpenApi.parseOpenApi(openAPI, serviceName);
        if (apiInfos == null || apiInfos.isEmpty()) {
            logger.warn("服务[{}]的API元数据解析结果为空", serviceName);
            apiInfos = new java.util.ArrayList<>();
        }

        // 3. 存储到本地缓存
        cacheService.put(serviceName, apiInfos);
        logger.info("成功同步服务[{}]的API元数据到本地缓存，共{}个接口", serviceName, apiInfos.size());

        // 4. （可选）存储到数据库（先删除旧数据，再插入新数据，保证同步最新）
        // TODO: 实现数据库存储逻辑

        return apiInfos;
    }
    
    /**
     * 获取指定服务的API元数据（优先从缓存获取）
     * 
     * 流程说明：
     * 1. 首先尝试从本地缓存获取
     * 2. 如果缓存中不存在，则从服务注册中心获取并解析
     * 3. 将解析结果存储到缓存中
     * 
     * @param serviceName 服务名称
     * @return API信息列表
     */
    public List<ApiInfo> getServiceApiInfos(String serviceName) {
        // 参数校验
        if (serviceName == null || serviceName.trim().isEmpty()) {
            throw new IllegalArgumentException("服务名称不能为空");
        }

        RuleEvaluationResult ruleResult = applyRules(serviceName, null, "GET");
        if (ruleResult.isMatched() && "DENY".equalsIgnoreCase(ruleResult.getFinalDecision())) {
            throw new RuntimeException("访问被规则引擎拒绝：" + ruleResult.getMessage());
        }
        
        // 1. 尝试从缓存获取
        List<ApiInfo> apiInfos = cacheService.get(serviceName);
        if (apiInfos != null && !apiInfos.isEmpty()) {
            logger.info("从缓存中获取服务[{}]的API元数据，共{}个接口", serviceName, apiInfos.size());
            return apiInfos;
        }
        
        // 2. 缓存中不存在，从服务注册中心获取并同步到缓存
        logger.info("缓存中不存在服务[{}]的API元数据，开始从服务注册中心获取", serviceName);
        return syncServiceApiMetadata(serviceName);
    }

    private RuleEvaluationResult applyRules(String serviceName, String apiPath, String method) {
        if (ruleEngine == null) {
            return new RuleEvaluationResult();
        }
        RuleContext context = RuleContext.builder()
                .serviceName(serviceName)
                .apiPath(apiPath)
                .httpMethod(method)
                .build();
        return ruleEngine.evaluate(context);
    }
    
    /**
     * 刷新指定服务的缓存
     * 从缓存中移除该服务的数据，下次获取时会重新加载
     * 
     * @param serviceName 服务名称
     * @return 如果刷新成功返回true，否则返回false
     */
    public boolean refreshServiceCache(String serviceName) {
        if (serviceName == null || serviceName.trim().isEmpty()) {
            throw new IllegalArgumentException("服务名称不能为空");
        }
        
        logger.info("刷新服务[{}]的缓存", serviceName);
        return cacheService.refresh(serviceName);
    }
    
    /**
     * 刷新所有服务的缓存
     * 清除所有缓存数据
     */
    public void refreshAllCache() {
        logger.info("刷新所有服务的缓存");
        cacheService.refreshAll();
    }
    
    /**
     * 获取缓存统计信息
     * 
     * @return 包含缓存统计信息的Map
     */
    public java.util.Map<String, Object> getCacheStats() {
        return cacheService.getCacheStats();
    }

}
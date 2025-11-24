package org.example.maybeRole.config;

import org.example.maybeRole.utile.ParseOpenApi;
import org.example.maybeRole.Service.InMemoryRuleRepository;
import org.example.maybeRole.Service.RuleRepository;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.lang.NonNull;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.time.Duration;

/**
 * 应用配置类
 * 用于配置Spring Bean，包括RestTemplate、ParseOpenApi等
 * 
 * 该类负责配置应用程序所需的各种Bean，包括HTTP客户端、API解析器、
 * CORS跨域支持以及安全过滤器等核心组件
 * 
 * @author maybe-role
 */
@Configuration
@EnableConfigurationProperties({MaybeRoleSecurityProperties.class, MaybeRoleOAuth2Properties.class})
public class AppConfig {
    
    /**
     * 配置RestTemplate Bean
     * 用于HTTP请求，设置了连接超时和读取超时时间
     * 
     * RestTemplate是Spring提供的用于访问REST服务的工具类，
     * 在本应用中主要用于访问其他微服务的OpenAPI文档
     * 
     * @param builder RestTemplateBuilder，Spring Boot提供的构建器
     * @return RestTemplate实例
     */
    @Bean
    public RestTemplate restTemplate(RestTemplateBuilder builder) {
        // 设置连接超时时间：5秒
        // 设置读取超时时间：10秒
        return builder
                .setConnectTimeout(Duration.ofSeconds(5))
                .setReadTimeout(Duration.ofSeconds(10))
                .build();
    }
    
    /**
     * 配置ParseOpenApi Bean
     * OpenAPI解析工具类，用于解析Swagger/OpenAPI规范
     * 
     * 该Bean用于解析从其他微服务获取的OpenAPI文档，
     * 将其转换为内部统一的数据结构
     * 
     * @return ParseOpenApi实例
     */
    @Bean
    public ParseOpenApi parseOpenApi() {
        return new ParseOpenApi();
    }
    
    /**
     * 配置CORS跨域支持
     * 允许前端应用与后端服务进行跨域通信
     * 
     * 配置/api/**路径下的接口支持跨域访问，允许所有源、
     * 指定的HTTP方法和所有请求头
     * 
     * @return WebMvcConfigurer实例
     */
    @Bean
    public WebMvcConfigurer corsConfigurer() {
        return new WebMvcConfigurer() {
            @Override
            public void addCorsMappings(@NonNull CorsRegistry registry) {
                registry.addMapping("/api/**")
                        .allowedOrigins("*")
                        .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                        .allowedHeaders("*")
                        .allowCredentials(false);
            }
        };
    }

    /**
     * 密钥校验过滤器注册
     * 
     * 注册MaybeRoleAccessKeyFilter过滤器，用于保护API接口的安全访问
     * 通过检查请求头中的密钥来验证请求的合法性
     * 
     * @param securityProperties 安全配置属性
     * @return FilterRegistrationBean实例
     */
    @Bean
    public FilterRegistrationBean<MaybeRoleAccessKeyFilter> maybeRoleAccessKeyFilter(MaybeRoleSecurityProperties securityProperties) {
        FilterRegistrationBean<MaybeRoleAccessKeyFilter> registrationBean = new FilterRegistrationBean<>();
        registrationBean.setFilter(new MaybeRoleAccessKeyFilter(securityProperties));
        registrationBean.setOrder(Integer.MIN_VALUE + 100);
        registrationBean.setName("maybeRoleAccessKeyFilter");
        return registrationBean;
    }

    /**
     * 简单规则仓库实现，后续可替换为数据库/JPA实现
     */
    @Bean
    public RuleRepository ruleRepository() {
        return new InMemoryRuleRepository();
    }
}
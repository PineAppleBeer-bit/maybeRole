package org.example.maybeRole.config;

import org.example.maybeRole.utile.ParseOpenApi;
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
 * @author maybe-role
 */
@Configuration
@EnableConfigurationProperties({MaybeRoleSecurityProperties.class, MaybeRoleOAuth2Properties.class})
public class AppConfig {
    
    /**
     * 配置RestTemplate Bean
     * 用于HTTP请求，设置了连接超时和读取超时时间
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
     */
    @Bean
    public FilterRegistrationBean<MaybeRoleAccessKeyFilter> maybeRoleAccessKeyFilter(MaybeRoleSecurityProperties securityProperties) {
        FilterRegistrationBean<MaybeRoleAccessKeyFilter> registrationBean = new FilterRegistrationBean<>();
        registrationBean.setFilter(new MaybeRoleAccessKeyFilter(securityProperties));
        registrationBean.setOrder(Integer.MIN_VALUE + 100);
        registrationBean.setName("maybeRoleAccessKeyFilter");
        return registrationBean;
    }
}
package org.example.maybeRole.Service;

import org.example.maybeRole.config.MaybeRoleOAuth2Properties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.locks.ReentrantLock;

/**
 * 组件内部使用的 OAuth2 token 获取器
 * 支持简单缓存，避免每次请求都去授权中心获取token
 * 
 * 该类负责从OAuth2授权服务器获取访问令牌，并提供简单的缓存机制来避免频繁请求
 * 支持多种授权模式，包括client_credentials和password模式
 * 
 * @author maybe-role
 */
@Component
public class MaybeRoleOAuth2TokenProvider {

    private static final Logger logger = LoggerFactory.getLogger(MaybeRoleOAuth2TokenProvider.class);

    private final RestTemplate restTemplate;
    private final MaybeRoleOAuth2Properties oauth2Properties;
    private final ReentrantLock lock = new ReentrantLock();

    private volatile TokenHolder tokenHolder;

    /**
     * 构造函数，注入必要的依赖
     * 
     * @param restTemplate RestTemplate实例，用于发起HTTP请求获取token
     * @param oauth2Properties OAuth2配置属性，包含获取token所需的各种参数
     */
    public MaybeRoleOAuth2TokenProvider(RestTemplate restTemplate,
                                        MaybeRoleOAuth2Properties oauth2Properties) {
        this.restTemplate = restTemplate;
        this.oauth2Properties = oauth2Properties;
    }

    /**
     * 获取可用 access token（如果未启用配置则返回 null）
     * 
     * 该方法首先检查配置是否启用，然后检查缓存中是否有有效的token
     * 如果没有有效token，则请求新的token并缓存
     * 
     * @return 有效的access token字符串，如果未启用配置或获取失败则返回null
     */
    @Nullable
    public String getAccessToken() {
        // 检查OAuth2配置是否启用
        if (oauth2Properties == null || !oauth2Properties.isEnabled()) {
            return null;
        }

        // 检查缓存中是否有有效token
        TokenHolder holder = tokenHolder;
        if (holder != null && !holder.isExpired()) {
            return holder.token;
        }

        // 加锁以确保线程安全
        lock.lock();
        try {
            // 双重检查，防止重复获取token
            holder = tokenHolder;
            if (holder != null && !holder.isExpired()) {
                return holder.token;
            }
            // 请求新的token并更新缓存
            tokenHolder = requestNewToken();
            return tokenHolder != null ? tokenHolder.token : null;
        } finally {
            lock.unlock();
        }
    }

    /**
     * 调用授权中心获取新的 access token，并根据配置处理不同授权模式
     *
     * @return 包含token与过期时间的持有对象，若请求失败则返回 null
     */
    private TokenHolder requestNewToken() {
        // 获取token端点URL
        String tokenUri = oauth2Properties.getTokenUri();
        if (!StringUtils.hasText(tokenUri)) {
            logger.warn("未配置 maybe-role.oauth2.token-uri，无法获取token");
            return null;
        }
        final String resolvedTokenUri = Objects.requireNonNull(tokenUri);

        // 构建请求头
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        headers.setAccept(new ArrayList<>(Collections.singletonList(MediaType.APPLICATION_JSON)));

        // 添加Basic认证头（如果配置了客户端ID和密钥）
        if (StringUtils.hasText(oauth2Properties.getClientId())
                && StringUtils.hasText(oauth2Properties.getClientSecret())) {
            String raw = oauth2Properties.getClientId() + ":" + oauth2Properties.getClientSecret();
            String basic = Base64.getEncoder().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
            headers.add(HttpHeaders.AUTHORIZATION, "Basic " + basic);
        }

        // 构建请求参数
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        if (StringUtils.hasText(oauth2Properties.getGrantType())) {
            form.add("grant_type", oauth2Properties.getGrantType());
        }
        if (StringUtils.hasText(oauth2Properties.getScope())) {
            form.add("scope", oauth2Properties.getScope());
        }
        
        // 根据授权模式添加特定参数
        if ("password".equalsIgnoreCase(oauth2Properties.getGrantType())) {
            form.add("username", oauth2Properties.getUsername());
            form.add("password", oauth2Properties.getPassword());
        } else if ("client_credentials".equalsIgnoreCase(oauth2Properties.getGrantType())) {
            // 某些授权服务器要求 form 中也携带 client 信息
            if (StringUtils.hasText(oauth2Properties.getClientId())) {
                form.add("client_id", oauth2Properties.getClientId());
            }
            if (StringUtils.hasText(oauth2Properties.getClientSecret())) {
                form.add("client_secret", oauth2Properties.getClientSecret());
            }
        }

        try {
            // 发起请求获取token
            HttpEntity<MultiValueMap<String, String>> entity = new HttpEntity<>(form, headers);
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    resolvedTokenUri,
                    HttpMethod.POST,
                    entity,
                    new ParameterizedTypeReference<Map<String, Object>>() {}
            );
            Map<String, Object> resp = response.getBody();
            if (resp == null || resp.isEmpty()) {
                logger.warn("获取token失败：返回为空");
                return null;
            }
            
            // 解析响应中的token
            Object tokenObj = resp.get("access_token");
            if (!(tokenObj instanceof String)) {
                logger.warn("获取token失败：未包含access_token字段");
                return null;
            }
            String token = (String) tokenObj;
            
            // 解析token过期时间
            long expiresIn = 300;
            Object expiresObj = resp.get("expires_in");
            if (expiresObj instanceof Number) {
                expiresIn = ((Number) expiresObj).longValue();
            } else if (expiresObj instanceof String && StringUtils.hasText((String) expiresObj)) {
                try {
                    expiresIn = Long.parseLong((String) expiresObj);
                } catch (NumberFormatException ignored) {
                }
            }
            
            // 计算token过期时间（考虑刷新缓冲时间）
            long buffer = Math.max(0, oauth2Properties.getRefreshBufferSeconds());
            Instant expireAt = Instant.now().plusSeconds(Math.max(60, expiresIn) - buffer);
            logger.info("成功获取 OAuth2 token，有效期 {} 秒", expiresIn);
            return new TokenHolder(token, expireAt);
        } catch (Exception ex) {
            logger.error("获取 OAuth2 token 失败：{}", ex.getMessage(), ex);
            return null;
        }
    }

    /**
     * 简单的 token 持有对象，用于封装 token 字符串及其过期时间
     */
    private static class TokenHolder {
        private final String token;
        private final Instant expireAt;

        /**
         * 构造函数，创建一个新的token持有对象
         * 
         * @param token     实际的 access token
         * @param expireAt  过期时间点
         */
        TokenHolder(String token, Instant expireAt) {
            this.token = token;
            this.expireAt = expireAt;
        }

        /**
         * 判断 token 是否已经过期
         *
         * @return true 表示已过期，false表示仍然有效
         */
        boolean isExpired() {
            return expireAt != null && Instant.now().isAfter(expireAt);
        }
    }
}

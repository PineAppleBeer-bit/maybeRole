package org.example.maybeRole.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * maybe-role 组件中用于访问受保护接口的 OAuth2 配置
 * 引入组件的服务只需通过配置文件声明即可，无需编写额外代码
 * 
 * 该配置类用于管理maybe-role组件的OAuth2相关配置，
 * 支持通过OAuth2协议获取访问令牌以访问受保护的接口
 * 
 * @author maybe-role
 */
@ConfigurationProperties(prefix = "maybe-role.oauth2")
public class MaybeRoleOAuth2Properties {

    /**
     * 是否启用 OAuth2 方式获取 access token
     * 
     * 当设置为true时，将启用OAuth2认证功能，
     * 在访问受保护接口时自动获取并携带access token
     */
    private boolean enabled = false;

    /**
     * 获取 token 的地址，例如：http://localhost:9090/oauth/token
     * 
     * 指定OAuth2授权服务器的token端点URL，
     * 用于获取访问令牌
     */
    private String tokenUri;

    /**
     * OAuth 客户端 id
     * 
     * OAuth2客户端的唯一标识符，用于向授权服务器标识客户端身份
     */
    private String clientId;

    /**
     * OAuth 客户端密钥
     *
     * OAuth2客户端的密钥，与客户端ID配对使用，
     * 用于向授权服务器证明客户端身份
     */
    private String clientSecret;

    /**
     * 授权模式，默认 client_credentials，可配置 password 等
     * 
     * 指定OAuth2授权模式，支持client_credentials（客户端凭证模式）
     * 和password（密码模式）等，根据实际需求进行配置
     */
    private String grantType = "client_credentials";

    /**
     * 申请的 scope，可选
     * 
     * 指定请求的权限范围，用于限制访问令牌的权限，
     * 可根据授权服务器的配置进行设置
     */
    private String scope;

    /**
     * 使用 password 模式时的用户名（可选）
     * 
     * 当授权模式设置为password时，指定用于获取访问令牌的用户名
     */
    private String username;

    /**
     * 使用 password 模式时的密码（可选）
     * 
     * 当授权模式设置为password时，指定用于获取访问令牌的用户密码
     */
    private String password;

    /**
     * token 过期前多少秒主动刷新，默认 60秒
     * 
     * 指定在访问令牌过期前多少秒主动刷新令牌，
     * 避免因令牌过期导致的请求失败
     */
    private long refreshBufferSeconds = 60;

    /**
     * 获取是否启用OAuth2配置
     * 
     * @return true表示启用OAuth2，false表示禁用
     */
    public boolean isEnabled() {
        return enabled;
    }

    /**
     * 设置是否启用OAuth2配置
     * 
     * @param enabled true表示启用OAuth2，false表示禁用
     */
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    /**
     * 获取token端点URL
     * 
     * @return token端点URL
     */
    public String getTokenUri() {
        return tokenUri;
    }

    /**
     * 设置token端点URL
     * 
     * @param tokenUri token端点URL
     */
    public void setTokenUri(String tokenUri) {
        this.tokenUri = tokenUri;
    }

    /**
     * 获取客户端ID
     * 
     * @return 客户端ID
     */
    public String getClientId() {
        return clientId;
    }

    /**
     * 设置客户端ID
     * 
     * @param clientId 客户端ID
     */
    public void setClientId(String clientId) {
        this.clientId = clientId;
    }

    /**
     * 获取客户端密钥
     * 
     * @return 客户端密钥
     */
    public String getClientSecret() {
        return clientSecret;
    }

    /**
     * 设置客户端密钥
     * 
     * @param clientSecret 客户端密钥
     */
    public void setClientSecret(String clientSecret) {
        this.clientSecret = clientSecret;
    }

    /**
     * 获取授权模式
     * 
     * @return 授权模式
     */
    public String getGrantType() {
        return grantType;
    }

    /**
     * 设置授权模式
     * 
     * @param grantType 授权模式
     */
    public void setGrantType(String grantType) {
        this.grantType = grantType;
    }

    /**
     * 获取权限范围
     * 
     * @return 权限范围
     */
    public String getScope() {
        return scope;
    }

    /**
     * 设置权限范围
     * 
     * @param scope 权限范围
     */
    public void setScope(String scope) {
        this.scope = scope;
    }

    /**
     * 获取用户名（password模式使用）
     * 
     * @return 用户名
     */
    public String getUsername() {
        return username;
    }

    /**
     * 设置用户名（password模式使用）
     * 
     * @param username 用户名
     */
    public void setUsername(String username) {
        this.username = username;
    }

    /**
     * 获取密码（password模式使用）
     * 
     * @return 密码
     */
    public String getPassword() {
        return password;
    }

    /**
     * 设置密码（password模式使用）
     * 
     * @param password 密码
     */
    public void setPassword(String password) {
        this.password = password;
    }

    /**
     * 获取令牌刷新缓冲时间（秒）
     * 
     * @return 令牌刷新缓冲时间
     */
    public long getRefreshBufferSeconds() {
        return refreshBufferSeconds;
    }

    /**
     * 设置令牌刷新缓冲时间（秒）
     * 
     * @param refreshBufferSeconds 令牌刷新缓冲时间
     */
    public void setRefreshBufferSeconds(long refreshBufferSeconds) {
        this.refreshBufferSeconds = refreshBufferSeconds;
    }
}
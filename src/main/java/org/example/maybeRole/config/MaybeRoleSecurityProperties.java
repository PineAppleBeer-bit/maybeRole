package org.example.maybeRole.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

/**
 * maybe-role 组件的安全配置
 * 可在外部应用中通过配置文件设置访问密钥，实现服务之间的安全互通
 * 
 * 该配置类用于管理maybe-role组件的安全相关配置，
 * 包括是否启用安全校验、共享密钥、Header名称以及受保护路径等
 * 
 * @author maybe-role
 */
@ConfigurationProperties(prefix = "maybe-role.security")
public class MaybeRoleSecurityProperties {

    /**
     * 是否启用安全密钥校验
     * 
     * 当设置为true时，将启用访问密钥校验功能，
     * 对配置的受保护路径进行访问控制
     */
    private boolean enabled = false;

    /**
     * 共享密钥内容，需要在各服务之间保持一致
     * 
     * 用于服务间安全通信的共享密钥，所有需要相互访问的服务
     * 必须配置相同的共享密钥才能通过安全校验
     */
    private String sharedKey;

    /**
     * Header 名称，可自定义，默认：X-Role-Access-Key
     * 
     * 指定在HTTP请求中携带访问密钥的Header名称，
     * 默认使用X-Role-Access-Key作为Header名称
     */
    private String headerName = "X-Role-Access-Key";

    /**
     * 需要保护的路径（Ant 风格匹配），默认仅保护 /v3/api-docs
     * 
     * 使用Ant风格的路径匹配模式，指定需要进行安全校验的路径，
     * 支持通配符匹配，如/api/**表示保护/api/下的所有路径
     */
    private List<String> protectedPaths = new ArrayList<>(java.util.Collections.singletonList("/v3/api-docs"));

    /**
     * 获取是否启用安全校验的配置
     * 
     * @return true表示启用安全校验，false表示禁用
     */
    public boolean isEnabled() {
        return enabled;
    }

    /**
     * 设置是否启用安全校验
     * 
     * @param enabled true表示启用安全校验，false表示禁用
     */
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    /**
     * 获取共享密钥
     * 
     * @return 共享密钥字符串
     */
    public String getSharedKey() {
        return sharedKey;
    }

    /**
     * 设置共享密钥
     * 
     * @param sharedKey 共享密钥字符串
     */
    public void setSharedKey(String sharedKey) {
        this.sharedKey = sharedKey;
    }

    /**
     * 获取Header名称
     * 
     * @return Header名称
     */
    public String getHeaderName() {
        return headerName;
    }

    /**
     * 设置Header名称
     * 
     * @param headerName Header名称
     */
    public void setHeaderName(String headerName) {
        this.headerName = headerName;
    }

    /**
     * 获取受保护路径列表
     * 
     * @return 受保护路径列表
     */
    public List<String> getProtectedPaths() {
        return protectedPaths;
    }

    /**
     * 设置受保护路径列表
     * 
     * @param protectedPaths 受保护路径列表
     */
    public void setProtectedPaths(List<String> protectedPaths) {
        this.protectedPaths = protectedPaths;
    }
}
package org.example.maybeRole.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

/**
 * maybe-role 组件的安全配置
 * 可在外部应用中通过配置文件设置访问密钥，实现服务之间的安全互通
 */
@ConfigurationProperties(prefix = "maybe-role.security")
public class MaybeRoleSecurityProperties {

    /**
     * 是否启用安全密钥校验
     */
    private boolean enabled = false;

    /**
     * 共享密钥内容，需要在各服务之间保持一致
     */
    private String sharedKey;

    /**
     * Header 名称，可自定义，默认：X-Role-Access-Key
     */
    private String headerName = "X-Role-Access-Key";

    /**
     * 需要保护的路径（Ant 风格匹配），默认仅保护 /v3/api-docs
     */
    private List<String> protectedPaths = new ArrayList<>(java.util.Collections.singletonList("/v3/api-docs"));

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getSharedKey() {
        return sharedKey;
    }

    public void setSharedKey(String sharedKey) {
        this.sharedKey = sharedKey;
    }

    public String getHeaderName() {
        return headerName;
    }

    public void setHeaderName(String headerName) {
        this.headerName = headerName;
    }

    public List<String> getProtectedPaths() {
        return protectedPaths;
    }

    public void setProtectedPaths(List<String> protectedPaths) {
        this.protectedPaths = protectedPaths;
    }
}


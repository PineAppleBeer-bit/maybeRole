package org.example.maybeRole.config;

import org.springframework.lang.NonNull;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 访问密钥过滤器
 * 其他服务引入组件后，可通过配置 maybe-role.security.* 参数启用
 * 当请求命中受保护路径时，会校验 Header 中的密钥是否正确
 * 
 * 该过滤器用于保护服务的API接口，确保只有携带正确密钥的请求才能访问受保护的资源
 * 支持Ant风格的路径匹配模式，可以灵活配置需要保护的路径
 * 
 * @author maybe-role
 */
public class MaybeRoleAccessKeyFilter extends OncePerRequestFilter {

    private static final Logger logger = LoggerFactory.getLogger(MaybeRoleAccessKeyFilter.class);

    private final MaybeRoleSecurityProperties securityProperties;
    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    /**
     * 构造函数，注入安全配置属性
     * 
     * @param securityProperties 安全配置属性，包含密钥、受保护路径等配置信息
     */
    public MaybeRoleAccessKeyFilter(MaybeRoleSecurityProperties securityProperties) {
        this.securityProperties = securityProperties;
    }

    /**
     * 判断是否需要对当前请求执行过滤逻辑
     *
     * @param request 当前请求对象
     * @return true 表示跳过过滤（未启用、无密钥或未命中受保护路径）
     */
    @Override
    protected boolean shouldNotFilter(@NonNull HttpServletRequest request) {
        // 检查安全配置是否启用且配置了共享密钥
        if (securityProperties == null
                || !securityProperties.isEnabled()
                || !StringUtils.hasText(securityProperties.getSharedKey())) {
            return true;
        }
        
        // 检查是否配置了受保护路径
        List<String> protectedPaths = securityProperties.getProtectedPaths();
        if (CollectionUtils.isEmpty(protectedPaths)) {
            return true;
        }
        
        // 获取请求路径并检查是否匹配受保护路径
        String requestUri = request.getRequestURI();
        String path = requestUri != null ? requestUri : "";
        for (String pattern : protectedPaths) {
            if (!StringUtils.hasText(pattern)) {
                continue;
            }
            String safePattern = pattern != null ? pattern : "";
            if (pathMatcher.match(safePattern, path)) {
                return false; // 匹配到受保护路径，需要执行过滤
            }
        }
        return true; // 未匹配到受保护路径，跳过过滤
    }

    /**
     * 对命中的受保护路径执行密钥校验逻辑
     *
     * @param request 当前请求
     * @param response 响应对象
     * @param filterChain 过滤器链
     * @throws ServletException servlet异常
     * @throws IOException IO异常
     */
    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain) throws ServletException, IOException {
        // 获取配置的Header名称和共享密钥
        String headerName = StringUtils.hasText(securityProperties.getHeaderName())
                ? securityProperties.getHeaderName()
                : "X-Role-Access-Key";
        String sharedKey = securityProperties.getSharedKey();
        
        // 获取请求中的密钥
        String incomingKey = request.getHeader(Objects.requireNonNull(headerName, "headerName"));

        // 校验密钥是否正确
        if (!StringUtils.hasText(sharedKey) || !sharedKey.equals(incomingKey)) {
            logger.warn("访问受限：请求路径 {} 缺少合法密钥", request.getRequestURI());
            // 密钥不正确，返回401未授权状态
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.getOutputStream().write("{\"success\":false,\"message\":\"unauthorized\"}".getBytes(StandardCharsets.UTF_8));
            return;
        }

        // 密钥正确，继续执行过滤器链
        filterChain.doFilter(request, response);
    }
}

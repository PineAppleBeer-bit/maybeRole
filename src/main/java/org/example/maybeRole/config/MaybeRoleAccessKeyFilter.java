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
 */
public class MaybeRoleAccessKeyFilter extends OncePerRequestFilter {

    private static final Logger logger = LoggerFactory.getLogger(MaybeRoleAccessKeyFilter.class);

    private final MaybeRoleSecurityProperties securityProperties;
    private final AntPathMatcher pathMatcher = new AntPathMatcher();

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
        if (securityProperties == null
                || !securityProperties.isEnabled()
                || !StringUtils.hasText(securityProperties.getSharedKey())) {
            return true;
        }
        List<String> protectedPaths = securityProperties.getProtectedPaths();
        if (CollectionUtils.isEmpty(protectedPaths)) {
            return true;
        }
        String requestUri = request.getRequestURI();
        String path = requestUri != null ? requestUri : "";
        for (String pattern : protectedPaths) {
            if (!StringUtils.hasText(pattern)) {
                continue;
            }
            String safePattern = pattern != null ? pattern : "";
            if (pathMatcher.match(safePattern, path)) {
                return false;
            }
        }
        return true;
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
        String headerName = StringUtils.hasText(securityProperties.getHeaderName())
                ? securityProperties.getHeaderName()
                : "X-Role-Access-Key";
        String sharedKey = securityProperties.getSharedKey();
        String incomingKey = request.getHeader(Objects.requireNonNull(headerName, "headerName"));

        if (!StringUtils.hasText(sharedKey) || !sharedKey.equals(incomingKey)) {
            logger.warn("访问受限：请求路径 {} 缺少合法密钥", request.getRequestURI());
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.getOutputStream().write("{\"success\":false,\"message\":\"unauthorized\"}".getBytes(StandardCharsets.UTF_8));
            return;
        }

        filterChain.doFilter(request, response);
    }
}


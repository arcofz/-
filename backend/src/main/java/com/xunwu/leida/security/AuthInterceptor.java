package com.xunwu.leida.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 解析 Authorization: Bearer <JWT> 并写入 UserContext。
 * 无 token 或 token 无效/过期都放行（匿名）；受保护接口由 UserContext.require() 返回 401。
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtUtil jwtUtil;

    public AuthInterceptor(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        // 预检请求直接放行
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith(BEARER_PREFIX)) {
            return true;
        }
        CurrentUser user = jwtUtil.parse(header.substring(BEARER_PREFIX.length()).trim());
        // 无效/过期 token 按匿名放行,受保护接口由 UserContext.require() 返回 401。
        // 这样公开的 /items、/categories、/auth/login 不会被旧 token 挡住。
        if (user == null) {
            return true;
        }
        UserContext.set(user);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        // 线程复用，必须清理上下文
        UserContext.clear();
    }
}

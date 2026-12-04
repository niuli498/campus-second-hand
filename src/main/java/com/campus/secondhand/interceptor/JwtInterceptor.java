
package com.campus.secondhand.interceptor;

import com.campus.secondhand.util.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class JwtInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler) throws Exception {

        // 允许跨域预检请求通过
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        // 获取请求头中的JWT令牌
        String authorization = request.getHeader("Authorization");

        // 检查令牌是否存在
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"message\":\"请先登录！\"}");
            return false;
        }

        // 提取令牌
        String token = authorization.substring(7);

        // 验证令牌
        if (!JwtUtil.validateToken(token)) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"message\":\"登录令牌无效或已过期！\"}");
            return false;
        }

        // 获取用户ID和角色
        Long userId = JwtUtil.getUserId(token);
        String role = JwtUtil.getRole(token);

        // 保存用户信息
        request.setAttribute("userId", userId);
        request.setAttribute("role", role);

        // 管理员接口权限验证
        String requestURI = request.getRequestURI();

        if (requestURI.contains("/admin/")) {

            if (!"ADMIN".equalsIgnoreCase(role)) {
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write("{\"message\":\"权限不足，只有管理员可以执行此操作！\"}");
                return false;
            }
        }

        return true;
    }
}

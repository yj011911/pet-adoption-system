package com.example.security;


import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class JwtInterceptor implements HandlerInterceptor {

    @Autowired
    private JwtUtil jwtUtil;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 1.获取请求头中的 Token
        String authHeader = request.getHeader("Authorization");

        // 2. 处理 Bearer 前缀
        String token = null;
        if( authHeader != null && authHeader.startsWith("Bearer ")){
            token = authHeader.substring(7);
        }

        // 3.如果没有 Token ，直接拦截
        if( token == null || token.isEmpty() ){
            sendError ( response,401,"未登录" );
            return false;
        }

        String username;
        int role; // 确保 JwtUtil 中有这个方法


        try{
            // 3. 尝试解析 Token ，如果过期或非法会抛出异常

            username = jwtUtil.extractUsername ( token );
            role = jwtUtil.extractRole ( token );

            String uri = request.getRequestURI();
            String method = request.getMethod();

            // 1. 定义管理员专属路径和操作
            boolean isAdminPath = uri.startsWith ( "/pets/admin" ) || uri.startsWith("/auth/admin") || uri.startsWith("/users/admin") || uri.startsWith("/posts/admin") || uri.startsWith("/stats/admin") || uri.startsWith("/appointments/admin");

            // 排除申请领养接口（普通用户也可以POST）
            boolean isApplyAdoption = uri.matches ( "/pets/\\d+/apply" );

            // 排除取消领养申请接口（普通用户取消自己的申请，Service 层会校验本人）
            boolean isCancelAdoption = uri.matches ( "/pets/my-adoptions/\\d+/cancel" );

            boolean isWriteOperation = uri.startsWith("/pets") &&
                    !isApplyAdoption &&
                    !isCancelAdoption &&
                    (method.equals("POST") || method.equals("DELETE") || method.equals("PUT"));


            // 2.如果是管理员路径或写操作，但不是管理员，直接拦截
            if((isAdminPath || isWriteOperation) && role != 1){
                sendError(response, 403, "权限不足，仅管理员可访问");
                return false;
            }

            request.setAttribute("username", username);
            return true;
        }catch (Exception e) {
            // 4. Token 无效或过期
            sendError ( response,401,"Token 无效或已过期" );
            return false;
        }

    }

    private void sendError(HttpServletResponse response, int code, String msg) throws Exception {
        response.setStatus(code);
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json; charset=utf-8");
        response.getWriter().write("{\"code\":" + code + ",\"message\":\"" + msg + "\"}");
    }


}

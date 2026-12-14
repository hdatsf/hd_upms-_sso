package com.upms.backend.common.security;

import com.upms.backend.common.exception.ForbiddenException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 读取控制器上的 @RequiresPerm / @LoginOnly。
 * 受保护的 /system/** 接口若未声明权限码，按 fail closed 拒绝。
 */
@Component
public class PermissionInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }
        RequiresPerm requiresPerm = handlerMethod.getMethodAnnotation(RequiresPerm.class);
        if (requiresPerm == null) {
            requiresPerm = handlerMethod.getBeanType().getAnnotation(RequiresPerm.class);
        }
        if (requiresPerm != null) {
            AuthContext context = AuthContextHolder.get();
            if (context == null) {
                throw new ForbiddenException();
            }
            if (!context.hasPermission(requiresPerm.value())) {
                throw new ForbiddenException();
            }
            return true;
        }
        if (handlerMethod.hasMethodAnnotation(LoginOnly.class)
                || handlerMethod.getBeanType().isAnnotationPresent(LoginOnly.class)) {
            if (AuthContextHolder.get() == null) {
                throw new ForbiddenException();
            }
            return true;
        }
        if (request.getRequestURI().startsWith("/system/")) {
            throw new ForbiddenException();
        }
        return true;
    }
}

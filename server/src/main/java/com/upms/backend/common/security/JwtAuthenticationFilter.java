package com.upms.backend.common.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.upms.backend.auth.service.JwtService;
import com.upms.backend.auth.service.TokenStore;
import com.upms.backend.common.api.Result;
import com.upms.backend.system.rbac.mapper.RelationMapper;
import com.upms.backend.system.user.entity.SysUser;
import com.upms.backend.system.user.mapper.UserMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataAccessException;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 服务端独立 access 校验：验签、typ、黑名单、用户状态、RBAC 上下文。
 * 不依赖网关，直连后端同样返回 401。
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    private final JwtService jwtService;
    private final TokenStore tokenStore;
    private final UserMapper userMapper;
    private final RelationMapper relationMapper;
    private final ObjectMapper objectMapper;

    public JwtAuthenticationFilter(JwtService jwtService,
                                   TokenStore tokenStore,
                                   UserMapper userMapper,
                                   RelationMapper relationMapper,
                                   ObjectMapper objectMapper) {
        this.jwtService = jwtService;
        this.tokenStore = tokenStore;
        this.userMapper = userMapper;
        this.relationMapper = relationMapper;
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String path = request.getRequestURI();
        return path.equals("/auth/login")
                || path.equals("/auth/refresh")
                || path.equals("/health")
                || path.equals("/error")
                || path.equals("/favicon.ico")
                || path.startsWith("/swagger-ui")
                || path.startsWith("/v3/api-docs")
                || path.startsWith("/webjars/")
                || path.startsWith("/actuator/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String token = extractBearer(request);
        if (token == null) {
            writeError(response, 401, "未登录或登录已过期");
            return;
        }

        try {
            JwtService.TokenClaims claims = jwtService.parseAccess(token);
            if (tokenStore.isBlacklisted(claims.jti())) {
                writeError(response, 401, "未登录或登录已过期");
                return;
            }
            SysUser user = userMapper.selectActiveById(claims.userId());
            if (user == null || user.getStatus() == null || user.getStatus() != 1) {
                writeError(response, 401, "未登录或登录已过期");
                return;
            }
            Set<String> permissions = new HashSet<>(relationMapper.selectPermissionCodesByUser(user.getId()));
            Set<String> roles = new HashSet<>();
            relationMapper.selectEnabledRolesByUser(user.getId())
                    .forEach(role -> roles.add(role.getRoleCode()));
            AuthContext context = new AuthContext(user.getId(), user.getUsername(), user.getDeptId(),
                    permissions, roles, claims.jti(), claims.sid(), claims.expEpochSecond());
            AuthContextHolder.set(context);
            SecurityContextHolder.getContext().setAuthentication(
                    new UsernamePasswordAuthenticationToken(user.getId(), null, List.of()));
            filterChain.doFilter(request, response);
        } catch (DataAccessException ex) {
            log.error("token store unavailable", ex);
            writeError(response, 500, "系统繁忙，请稍后重试");
        } catch (RuntimeException ex) {
            log.warn("auth rejected path={} reason={}", request.getRequestURI(), ex.getMessage());
            writeError(response, 401, "未登录或登录已过期");
        } finally {
            AuthContextHolder.clear();
            SecurityContextHolder.clearContext();
        }
    }

    private String extractBearer(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header == null || !header.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return null;
        }
        String token = header.substring(7).trim();
        return token.isEmpty() ? null : token;
    }

    private void writeError(HttpServletResponse response, int code, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getWriter(), Result.error(code, message));
    }
}

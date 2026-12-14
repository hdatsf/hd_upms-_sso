package com.upms.backend.auth.service;

import com.upms.backend.auth.dto.LoginRequest;
import com.upms.backend.auth.vo.LoginVO;
import com.upms.backend.auth.vo.RefreshVO;
import com.upms.backend.auth.vo.UserInfoVO;
import com.upms.backend.common.exception.BusinessException;
import com.upms.backend.common.security.AuthContext;
import com.upms.backend.common.security.AuthContextHolder;
import com.upms.backend.system.dept.entity.SysDept;
import com.upms.backend.system.dept.mapper.DeptMapper;
import com.upms.backend.system.menu.service.MenuService;
import com.upms.backend.system.menu.vo.MenuNodeVO;
import com.upms.backend.system.rbac.mapper.RelationMapper;
import com.upms.backend.system.role.entity.SysRole;
import com.upms.backend.system.user.entity.SysUser;
import com.upms.backend.system.user.mapper.UserMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private static final String INVALID_LOGIN = "用户名或密码错误";

    private final UserMapper userMapper;
    private final DeptMapper deptMapper;
    private final RelationMapper relationMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final TokenStore tokenStore;
    private final MenuService menuService;

    public AuthService(UserMapper userMapper,
                       DeptMapper deptMapper,
                       RelationMapper relationMapper,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       TokenStore tokenStore,
                       MenuService menuService) {
        this.userMapper = userMapper;
        this.deptMapper = deptMapper;
        this.relationMapper = relationMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.tokenStore = tokenStore;
        this.menuService = menuService;
    }

    public LoginVO login(LoginRequest request) {
        String username = request.username().trim();
        SysUser user = userMapper.selectActiveByUsername(username);
        if (user == null || !passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new BusinessException(400, INVALID_LOGIN);
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BusinessException(400, "账号已被禁用，请联系管理员");
        }

        String refreshJti = uuid();
        String accessJti = uuid();
        String refreshToken = jwtService.signRefresh(user.getId(), user.getUsername(), refreshJti);
        String accessToken = jwtService.signAccess(user.getId(), user.getUsername(), accessJti, refreshJti);
        tokenStore.saveRefresh(user.getId(), refreshJti, refreshToken, jwtService.refreshTtlSeconds());
        log.info("auth.login username={} userId={} result=success", user.getUsername(), user.getId());
        return new LoginVO(accessToken, refreshToken, "Bearer",
                jwtService.accessTtlSeconds(), jwtService.refreshTtlSeconds());
    }

    public RefreshVO refresh(String refreshToken) {
        JwtService.TokenClaims claims;
        try {
            claims = jwtService.parseRefresh(refreshToken);
        } catch (RuntimeException ex) {
            throw new BusinessException(401, "未登录或登录已过期");
        }
        String stored = tokenStore.getRefresh(claims.userId(), claims.jti());
        if (stored == null || !stored.equals(refreshToken)) {
            throw new BusinessException(401, "未登录或登录已过期");
        }
        SysUser user = userMapper.selectActiveById(claims.userId());
        if (user == null || user.getStatus() == null || user.getStatus() != 1) {
            throw new BusinessException(401, "未登录或登录已过期");
        }
        String accessToken = jwtService.signAccess(user.getId(), user.getUsername(), uuid(), claims.jti());
        return new RefreshVO(accessToken, refreshToken, "Bearer", jwtService.accessTtlSeconds());
    }

    public void logout() {
        AuthContext context = AuthContextHolder.get();
        if (context == null) {
            throw new BusinessException(401, "未登录或登录已过期");
        }
        long remaining = context.expEpochSecond() - java.time.Instant.now().getEpochSecond();
        if (remaining > 0) {
            tokenStore.blacklist(context.jti(), remaining);
        }
        tokenStore.deleteRefresh(context.userId(), context.sid());
        log.info("auth.logout userId={} jti={}", context.userId(),
                context.jti() == null ? null : context.jti().substring(0, Math.min(8, context.jti().length())));
    }

    public UserInfoVO userInfo() {
        AuthContext context = AuthContextHolder.get();
        if (context == null) {
            throw new BusinessException(401, "未登录或登录已过期");
        }
        SysUser user = userMapper.selectActiveById(context.userId());
        if (user == null || user.getStatus() == null || user.getStatus() != 1) {
            throw new BusinessException(401, "未登录或登录已过期");
        }
        SysDept dept = deptMapper.selectById(user.getDeptId());
        List<UserInfoVO.RoleInfo> roles = relationMapper.selectEnabledRolesByUser(user.getId()).stream()
                .map(this::toRoleInfo)
                .toList();
        List<String> permissions = relationMapper.selectPermissionCodesByUser(user.getId());
        return new UserInfoVO(user.getId(), user.getUsername(), user.getNickname(), user.getDeptId(),
                dept == null ? null : dept.getDeptName(), user.getStatus(), roles, permissions);
    }

    public List<MenuNodeVO> menus() {
        AuthContext context = AuthContextHolder.get();
        if (context == null) {
            throw new BusinessException(401, "未登录或登录已过期");
        }
        return menuService.userMenuTree(context.userId());
    }

    private UserInfoVO.RoleInfo toRoleInfo(SysRole role) {
        return new UserInfoVO.RoleInfo(role.getId(), role.getRoleCode(), role.getRoleName());
    }

    private String uuid() {
        return UUID.randomUUID().toString().replace("-", "");
    }
}

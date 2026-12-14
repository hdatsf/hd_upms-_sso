package com.upms.backend.system.user.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.upms.backend.auth.service.TokenStore;
import com.upms.backend.common.api.PageResult;
import com.upms.backend.common.exception.BusinessException;
import com.upms.backend.common.security.AuthContextHolder;
import com.upms.backend.system.dept.entity.SysDept;
import com.upms.backend.system.dept.mapper.DeptMapper;
import com.upms.backend.system.rbac.mapper.RelationMapper;
import com.upms.backend.system.rbac.vo.UserRoleRef;
import com.upms.backend.system.role.entity.SysRole;
import com.upms.backend.system.role.mapper.RoleMapper;
import com.upms.backend.system.user.dto.UserCreateRequest;
import com.upms.backend.system.user.dto.UserPageQuery;
import com.upms.backend.system.user.dto.UserUpdateRequest;
import com.upms.backend.system.user.entity.SysUser;
import com.upms.backend.system.user.mapper.UserMapper;
import com.upms.backend.system.user.vo.UserVO;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class UserService {

    private static final String DEFAULT_PASSWORD = "123456";
    private static final String USERNAME_PATTERN = "^[0-9]{6}$";

    private final UserMapper userMapper;
    private final DeptMapper deptMapper;
    private final RoleMapper roleMapper;
    private final RelationMapper relationMapper;
    private final PasswordEncoder passwordEncoder;
    private final TokenStore tokenStore;

    public UserService(UserMapper userMapper,
                       DeptMapper deptMapper,
                       RoleMapper roleMapper,
                       RelationMapper relationMapper,
                       PasswordEncoder passwordEncoder,
                       TokenStore tokenStore) {
        this.userMapper = userMapper;
        this.deptMapper = deptMapper;
        this.roleMapper = roleMapper;
        this.relationMapper = relationMapper;
        this.passwordEncoder = passwordEncoder;
        this.tokenStore = tokenStore;
    }

    public PageResult<UserVO> page(UserPageQuery query) {
        var wrapper = Wrappers.<SysUser>lambdaQuery()
                .like(StringUtils.hasText(query.getUsername()), SysUser::getUsername,
                        query.getUsername() == null ? null : query.getUsername().trim())
                .eq(query.getStatus() != null, SysUser::getStatus, query.getStatus())
                .eq(query.getDeptId() != null, SysUser::getDeptId, query.getDeptId())
                .orderByDesc(SysUser::getId);
        Page<SysUser> page = userMapper.selectPage(new Page<>(query.getCurrent(), query.getSize()), wrapper);
        Map<Long, String> deptNames = deptNames(page.getRecords().stream()
                .map(SysUser::getDeptId).filter(java.util.Objects::nonNull).collect(Collectors.toSet()));
        Map<Long, List<Long>> roleIdsByUser = new HashMap<>();
        Map<Long, List<String>> roleNamesByUser = new HashMap<>();
        List<Long> userIds = page.getRecords().stream().map(SysUser::getId).toList();
        if (!userIds.isEmpty()) {
            for (UserRoleRef ref : relationMapper.selectRolesByUserIds(userIds)) {
                roleIdsByUser.computeIfAbsent(ref.getUserId(), key -> new ArrayList<>()).add(ref.getRoleId());
                roleNamesByUser.computeIfAbsent(ref.getUserId(), key -> new ArrayList<>()).add(ref.getRoleName());
            }
        }
        List<UserVO> records = page.getRecords().stream()
                .map(user -> toVO(user, deptNames.get(user.getDeptId()),
                        roleIdsByUser.getOrDefault(user.getId(), List.of()),
                        roleNamesByUser.getOrDefault(user.getId(), List.of())))
                .toList();
        return PageResult.of(records, page.getTotal(), page.getSize(), page.getCurrent());
    }

    public UserVO detail(Long id) {
        SysUser user = require(id);
        Map<Long, String> deptNames = deptNames(List.of(user.getDeptId()));
        return toVO(user, deptNames.get(user.getDeptId()),
                relationMapper.selectRoleIdsByUser(id),
                relationMapper.selectRolesByUser(id).stream().map(SysRole::getRoleName).toList());
    }

    @Transactional
    public UserVO create(UserCreateRequest request) {
        String username = request.username();
        if (username == null || !username.matches(USERNAME_PATTERN)) {
            throw new BusinessException("用户名必须为6位数字");
        }
        if (userMapper.countByUsernameIncludeDeleted(username) > 0) {
            throw new BusinessException("用户名已存在");
        }
        SysDept dept = requireDept(request.deptId());
        String rawPassword = StringUtils.hasText(request.password()) ? request.password() : DEFAULT_PASSWORD;
        validatePassword(rawPassword);
        String nickname = request.nickname() == null ? null : request.nickname().trim();
        if (!StringUtils.hasText(nickname)) {
            throw new BusinessException("昵称不能为空");
        }
        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setNickname(nickname);
        user.setDeptId(dept.getId());
        user.setStatus(request.status() == null ? 1 : request.status());
        userMapper.insert(user);
        return toVO(user, dept.getDeptName(), List.of(), List.of());
    }

    @Transactional
    public void update(Long id, UserUpdateRequest request) {
        SysUser user = require(id);
        if (request.username() != null && !request.username().equals(user.getUsername())) {
            throw new BusinessException("用户名不可修改");
        }
        String nickname = request.nickname() == null ? null : request.nickname().trim();
        if (!StringUtils.hasText(nickname)) {
            throw new BusinessException("昵称不能为空");
        }
        SysDept dept = requireDept(request.deptId());
        if (request.status() == 0 && id.equals(AuthContextHolder.userIdOrZero())) {
            throw new BusinessException("不能操作当前登录账号");
        }
        user.setNickname(nickname);
        user.setDeptId(dept.getId());
        user.setStatus(request.status());
        userMapper.updateById(user);
    }

    @Transactional
    public void delete(Long id) {
        require(id);
        lockUser(id);
        if (id.equals(AuthContextHolder.userIdOrZero())) {
            throw new BusinessException("不能操作当前登录账号");
        }
        userMapper.deleteById(id);
        relationMapper.deactivateUserRoles(id, AuthContextHolder.userIdOrZero());
    }

    @Transactional
    public void updateStatus(Long id, Integer status) {
        require(id);
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException("状态值必须为0或1");
        }
        if (status == 0 && id.equals(AuthContextHolder.userIdOrZero())) {
            throw new BusinessException("不能操作当前登录账号");
        }
        SysUser user = new SysUser();
        user.setId(id);
        user.setStatus(status);
        userMapper.updateById(user);
    }

    @Transactional
    public void resetPassword(Long id) {
        require(id);
        SysUser user = new SysUser();
        user.setId(id);
        user.setPassword(passwordEncoder.encode(DEFAULT_PASSWORD));
        userMapper.updateById(user);
        // 重置密码后强制该账号所有端下线：删除全部 refreshToken；若重置的是当前账号，同时拉黑当前 access。
        tokenStore.deleteAllRefresh(id);
        if (id.equals(AuthContextHolder.userIdOrZero())) {
            var context = AuthContextHolder.get();
            if (context != null && context.jti() != null) {
                long remaining = context.expEpochSecond() - Instant.now().getEpochSecond();
                if (remaining > 0) {
                    tokenStore.blacklist(context.jti(), remaining);
                }
            }
        }
    }

    public List<Long> roleIds(Long id) {
        require(id);
        return relationMapper.selectRoleIdsByUser(id);
    }

    @Transactional
    public void assignRoles(Long id, List<Long> roleIds) {
        require(id);
        // 串行化同一用户的并发角色分配，避免“全删再插”在关联表唯一索引上死锁。
        lockUser(id);
        Set<Long> target = dedupe(roleIds);
        if (id.equals(AuthContextHolder.userIdOrZero()) && target.isEmpty()) {
            throw new BusinessException("不能移除当前登录账号的全部角色");
        }
        for (Long roleId : target) {
            if (roleId == null || roleMapper.selectById(roleId) == null) {
                throw new BusinessException("角色不存在或已删除");
            }
        }
        Long operator = AuthContextHolder.userIdOrZero();
        relationMapper.deactivateUserRoles(id, operator);
        for (Long roleId : target) {
            if (relationMapper.restoreUserRole(id, roleId, operator) == 0) {
                relationMapper.insertUserRole(id, roleId, operator);
            }
        }
    }

    public SysUser require(Long id) {
        SysUser user = id == null ? null : userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        return user;
    }

    /** 锁定用户行，若在加锁前用户已被并发删除则按“用户不存在”处理。 */
    private void lockUser(Long id) {
        if (relationMapper.lockUser(id) == null) {
            throw new BusinessException("用户不存在");
        }
    }

    private SysDept requireDept(Long deptId) {
        if (deptId == null) {
            throw new BusinessException("所属部门不能为空");
        }
        SysDept dept = deptMapper.selectById(deptId);
        if (dept == null) {
            throw new BusinessException("所属部门不存在");
        }
        return dept;
    }

    private void validatePassword(String password) {
        if (password.length() < 6 || password.length() > 64) {
            throw new BusinessException("密码长度必须为6-64位");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BusinessException("密码长度必须为6-64位");
        }
    }

    private Set<Long> dedupe(List<Long> ids) {
        if (ids == null) {
            throw new BusinessException("roleIds 不能为空");
        }
        return new LinkedHashSet<>(ids);
    }

    private Map<Long, String> deptNames(Collection<Long> deptIds) {
        if (deptIds == null || deptIds.isEmpty()) {
            return Map.of();
        }
        List<SysDept> depts = deptMapper.selectBatchIds(new ArrayList<>(new LinkedHashSet<>(deptIds)));
        return depts.stream().collect(Collectors.toMap(SysDept::getId, SysDept::getDeptName, (a, b) -> a));
    }

    private UserVO toVO(SysUser user, String deptName, List<Long> roleIds, List<String> roleNames) {
        return new UserVO(user.getId(), user.getUsername(), user.getNickname(), user.getDeptId(),
                deptName, user.getStatus(), roleIds, roleNames, user.getCreateTime(), user.getUpdateTime());
    }
}

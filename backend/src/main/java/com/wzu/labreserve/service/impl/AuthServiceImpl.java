package com.wzu.labreserve.service.impl;

import com.wzu.labreserve.common.BusinessException;
import com.wzu.labreserve.dto.AuthDtos;
import com.wzu.labreserve.entity.Role;
import com.wzu.labreserve.entity.User;
import com.wzu.labreserve.repository.RoleRepository;
import com.wzu.labreserve.repository.UserRepository;
import com.wzu.labreserve.security.JwtUtil;
import com.wzu.labreserve.security.SecurityUtils;
import com.wzu.labreserve.service.AuthService;
import com.wzu.labreserve.vo.AuthVos;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;

@Service
@Transactional
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public AuthServiceImpl(UserRepository userRepository, RoleRepository roleRepository,
                           PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    @Override
    public AuthVos.RegisterVO register(AuthDtos.RegisterRequest request) {
        String username = request.username().trim();
        if (userRepository.existsByUsername(username)) {
            throw BusinessException.conflict("用户名已存在");
        }
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(request.password()));
        String nickname = request.nickname() == null ? "" : request.nickname().trim();
        user.setNickname(nickname.isEmpty() ? username : nickname);
        user.setStatus(1);
        user.setTokenVersion(0);
        // 新用户默认分配最低权限角色：学生
        Role defaultRole = roleRepository.findByCode("STUDENT")
                .orElseThrow(() -> new IllegalStateException("系统缺少默认角色 STUDENT，请检查 data.sql"));
        user.getRoles().add(defaultRole);
        User saved = userRepository.save(user);
        return new AuthVos.RegisterVO(saved.getId(), saved.getUsername(), saved.getNickname());
    }

    @Override
    public AuthVos.LoginVO login(AuthDtos.LoginRequest request) {
        String username = request.username().trim();
        User user = userRepository.findWithRolesByUsername(username).orElse(null);
        // 用户名不存在与密码错误返回同一提示，避免泄露账号是否存在
        if (user == null || !passwordEncoder.matches(request.password(), user.getPassword())) {
            throw BusinessException.unauthorized("用户名或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw BusinessException.forbidden("账号已被禁用，请联系管理员");
        }
        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getTokenVersion());
        return new AuthVos.LoginVO(token, "Bearer", jwtUtil.getExpirationSeconds(), toCurrentUserVO(user));
    }

    @Override
    public void logout() {
        String username = SecurityUtils.currentUsername();
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> BusinessException.unauthorized("登录用户不存在"));
        user.setTokenVersion(user.getTokenVersion() + 1);
        userRepository.save(user);
    }

    @Override
    @Transactional(readOnly = true)
    public AuthVos.CurrentUserVO currentUser() {
        User user = userRepository.findWithRolesByUsername(SecurityUtils.currentUsername())
                .orElseThrow(() -> BusinessException.unauthorized("登录用户不存在"));
        return toCurrentUserVO(user);
    }

    private AuthVos.CurrentUserVO toCurrentUserVO(User user) {
        Set<String> roles = new TreeSet<>();
        Set<String> permissions = new TreeSet<>();
        user.getRoles().forEach(role -> {
            roles.add(role.getCode());
            role.getPermissions().forEach(p -> permissions.add(p.getCode()));
        });
        return new AuthVos.CurrentUserVO(user.getId(), user.getUsername(), user.getNickname(),
                List.copyOf(roles), List.copyOf(permissions));
    }
}

package com.wzu.labreserve.service.impl;

import com.wzu.labreserve.common.BusinessException;
import com.wzu.labreserve.common.PageResult;
import com.wzu.labreserve.dto.UserDtos;
import com.wzu.labreserve.entity.Role;
import com.wzu.labreserve.entity.User;
import com.wzu.labreserve.repository.ReservationRepository;
import com.wzu.labreserve.repository.RoleRepository;
import com.wzu.labreserve.repository.UserRepository;
import com.wzu.labreserve.security.SecurityUtils;
import com.wzu.labreserve.service.UserService;
import com.wzu.labreserve.vo.UserVos;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;

@Service
@Transactional
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final ReservationRepository reservationRepository;
    private final PasswordEncoder passwordEncoder;

    public UserServiceImpl(UserRepository userRepository, RoleRepository roleRepository,
                           ReservationRepository reservationRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.reservationRepository = reservationRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<UserVos.UserVO> page(int page, int size, String keyword, Integer status) {
        int p = Math.max(page, 0);
        int s = Math.min(Math.max(size, 1), 100);
        Page<User> result = userRepository.search(normalize(keyword), status,
                PageRequest.of(p, s, Sort.by(Sort.Direction.ASC, "id")));
        List<UserVos.UserVO> records = result.getContent().stream().map(this::toVO).toList();
        return new PageResult<>(result.getTotalElements(), p, s, records);
    }

    @Override
    @Transactional(readOnly = true)
    public UserVos.UserVO get(Long id) {
        return toVO(find(id));
    }

    @Override
    public UserVos.UserVO create(UserDtos.UserCreateRequest request) {
        String username = request.username().trim();
        if (userRepository.existsByUsername(username)) {
            throw BusinessException.conflict("用户名已存在");
        }
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setNickname(request.nickname() == null || request.nickname().isBlank() ? username : request.nickname().trim());
        user.setEmail(request.email());
        user.setStatus(1);
        user.setTokenVersion(0);
        if (request.roleIds() == null || request.roleIds().isEmpty()) {
            Role defaultRole = roleRepository.findByCode("STUDENT")
                    .orElseThrow(() -> new IllegalStateException("系统缺少默认角色 STUDENT"));
            user.getRoles().add(defaultRole);
        } else {
            user.setRoles(new HashSet<>(findRoles(request.roleIds())));
        }
        return toVO(userRepository.save(user));
    }

    @Override
    public UserVos.UserVO update(Long id, UserDtos.UserUpdateRequest request) {
        User user = find(id);
        if (request.nickname() != null) {
            user.setNickname(request.nickname().trim());
        }
        if (request.email() != null) {
            user.setEmail(request.email().trim());
        }
        return toVO(userRepository.save(user));
    }

    @Override
    public void delete(Long id) {
        User user = find(id);
        if (user.getUsername().equals(SecurityUtils.currentUsername())) {
            throw BusinessException.badRequest("不能删除当前登录用户");
        }
        if (reservationRepository.existsByUserId(id)) {
            throw BusinessException.conflict("该用户存在预约记录，无法删除");
        }
        userRepository.delete(user);
    }

    @Override
    public UserVos.UserVO updateStatus(Long id, UserDtos.StatusRequest request) {
        User user = find(id);
        if (user.getUsername().equals(SecurityUtils.currentUsername())) {
            throw BusinessException.badRequest("不能修改当前登录用户的状态");
        }
        user.setStatus(request.status());
        return toVO(userRepository.save(user));
    }

    @Override
    public UserVos.UserVO assignRoles(Long id, UserDtos.AssignRolesRequest request) {
        User user = find(id);
        if (user.getUsername().equals(SecurityUtils.currentUsername())) {
            throw BusinessException.badRequest("不能修改当前登录用户的角色");
        }
        List<Role> roles = findRoles(request.roleIds());
        user.setRoles(new HashSet<>(roles));
        return toVO(userRepository.save(user));
    }

    private User find(Long id) {
        return userRepository.findById(id).orElseThrow(() -> BusinessException.notFound("用户不存在"));
    }

    private List<Role> findRoles(List<Long> roleIds) {
        List<Long> ids = roleIds.stream().distinct().toList();
        List<Role> roles = roleRepository.findAllById(ids);
        if (roles.size() != ids.size()) {
            throw BusinessException.badRequest("存在无效的角色ID");
        }
        return roles;
    }

    private UserVos.UserVO toVO(User user) {
        List<String> roleCodes = user.getRoles().stream().map(Role::getCode).sorted().toList();
        return new UserVos.UserVO(user.getId(), user.getUsername(), user.getNickname(), user.getEmail(),
                user.getStatus(), roleCodes, user.getCreatedAt());
    }

    private static String normalize(String keyword) {
        return keyword == null || keyword.isBlank() ? null : keyword.trim();
    }
}

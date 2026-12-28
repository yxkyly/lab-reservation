package com.wzu.labreserve.service.impl;

import com.wzu.labreserve.common.BusinessException;
import com.wzu.labreserve.common.PageResult;
import com.wzu.labreserve.dto.RoleDtos;
import com.wzu.labreserve.entity.Permission;
import com.wzu.labreserve.entity.Role;
import com.wzu.labreserve.repository.PermissionRepository;
import com.wzu.labreserve.repository.RoleRepository;
import com.wzu.labreserve.repository.UserRepository;
import com.wzu.labreserve.service.RoleService;
import com.wzu.labreserve.vo.RoleVos;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;

@Service
@Transactional
public class RoleServiceImpl implements RoleService {

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final UserRepository userRepository;

    public RoleServiceImpl(RoleRepository roleRepository, PermissionRepository permissionRepository,
                           UserRepository userRepository) {
        this.roleRepository = roleRepository;
        this.permissionRepository = permissionRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<RoleVos.RoleVO> page(int page, int size, String keyword) {
        int p = Math.max(page, 0);
        int s = Math.min(Math.max(size, 1), 100);
        Page<Role> result = roleRepository.search(normalize(keyword),
                PageRequest.of(p, s, Sort.by(Sort.Direction.ASC, "id")));
        List<RoleVos.RoleVO> records = result.getContent().stream().map(this::toVO).toList();
        return new PageResult<>(result.getTotalElements(), p, s, records);
    }

    @Override
    @Transactional(readOnly = true)
    public RoleVos.RoleVO get(Long id) {
        return toVO(find(id));
    }

    @Override
    public RoleVos.RoleVO create(RoleDtos.RoleCreateRequest request) {
        String code = request.code().trim();
        if (roleRepository.existsByCode(code)) {
            throw BusinessException.conflict("角色编码已存在");
        }
        Role role = new Role();
        role.setCode(code);
        role.setName(request.name().trim());
        role.setDescription(request.description());
        if (request.permissionIds() != null && !request.permissionIds().isEmpty()) {
            role.setPermissions(new HashSet<>(findPermissions(request.permissionIds())));
        }
        return toVO(roleRepository.save(role));
    }

    @Override
    public RoleVos.RoleVO update(Long id, RoleDtos.RoleUpdateRequest request) {
        Role role = find(id);
        role.setName(request.name().trim());
        role.setDescription(request.description());
        return toVO(roleRepository.save(role));
    }

    @Override
    public void delete(Long id) {
        Role role = find(id);
        if ("SUPER_ADMIN".equals(role.getCode())) {
            throw BusinessException.badRequest("内置角色 SUPER_ADMIN 不允许删除");
        }
        if (userRepository.existsByRoleId(id)) {
            throw BusinessException.conflict("该角色下还有用户，无法删除，请先解除用户与该角色的关联");
        }
        roleRepository.delete(role);
    }

    @Override
    public RoleVos.RoleVO assignPermissions(Long id, RoleDtos.AssignPermissionsRequest request) {
        Role role = find(id);
        // 每次请求都会从数据库重新加载权限，修改后立即生效（无需重启服务）
        role.setPermissions(new HashSet<>(findPermissions(request.permissionIds())));
        return toVO(roleRepository.save(role));
    }

    @Override
    @Transactional(readOnly = true)
    public List<RoleVos.PermissionVO> listPermissions(String keyword) {
        return permissionRepository.search(normalize(keyword)).stream()
                .map(p -> new RoleVos.PermissionVO(p.getId(), p.getCode(), p.getName(), p.getDescription()))
                .toList();
    }

    private Role find(Long id) {
        return roleRepository.findWithPermissionsById(id)
                .orElseThrow(() -> BusinessException.notFound("角色不存在"));
    }

    private List<Permission> findPermissions(List<Long> permissionIds) {
        if (permissionIds == null || permissionIds.isEmpty()) {
            return List.of();
        }
        List<Long> ids = permissionIds.stream().distinct().toList();
        List<Permission> permissions = permissionRepository.findAllById(ids);
        if (permissions.size() != ids.size()) {
            throw BusinessException.badRequest("存在无效的权限ID");
        }
        return permissions;
    }

    private RoleVos.RoleVO toVO(Role role) {
        List<RoleVos.PermissionVO> permissions = role.getPermissions().stream()
                .sorted(Comparator.comparing(Permission::getId))
                .map(p -> new RoleVos.PermissionVO(p.getId(), p.getCode(), p.getName(), p.getDescription()))
                .toList();
        return new RoleVos.RoleVO(role.getId(), role.getCode(), role.getName(), role.getDescription(),
                permissions, role.getCreatedAt());
    }

    private static String normalize(String keyword) {
        return keyword == null || keyword.isBlank() ? null : keyword.trim();
    }
}

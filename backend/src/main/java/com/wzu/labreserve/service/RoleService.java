package com.wzu.labreserve.service;

import com.wzu.labreserve.common.PageResult;
import com.wzu.labreserve.dto.RoleDtos;
import com.wzu.labreserve.vo.RoleVos;

import java.util.List;

public interface RoleService {

    PageResult<RoleVos.RoleVO> page(int page, int size, String keyword);

    RoleVos.RoleVO get(Long id);

    RoleVos.RoleVO create(RoleDtos.RoleCreateRequest request);

    RoleVos.RoleVO update(Long id, RoleDtos.RoleUpdateRequest request);

    void delete(Long id);

    RoleVos.RoleVO assignPermissions(Long id, RoleDtos.AssignPermissionsRequest request);

    List<RoleVos.PermissionVO> listPermissions(String keyword);
}

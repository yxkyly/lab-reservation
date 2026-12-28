package com.wzu.labreserve.controller;

import com.wzu.labreserve.common.PageResult;
import com.wzu.labreserve.common.Result;
import com.wzu.labreserve.dto.RoleDtos;
import com.wzu.labreserve.service.RoleService;
import com.wzu.labreserve.vo.RoleVos;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag(name = "角色管理", description = "角色的增删改查、分配权限")
@RestController
@RequestMapping("/api/roles")
public class RoleController {

    private final RoleService roleService;

    public RoleController(RoleService roleService) {
        this.roleService = roleService;
    }

    @Operation(summary = "分页查询角色（支持编码/名称关键字搜索）")
    @GetMapping
    @PreAuthorize("hasAuthority('role:list')")
    public Result<PageResult<RoleVos.RoleVO>> page(@RequestParam(defaultValue = "0") int page,
                                                   @RequestParam(defaultValue = "10") int size,
                                                   @RequestParam(required = false) String keyword) {
        return Result.ok(roleService.page(page, size, keyword));
    }

    @Operation(summary = "查询角色详情（含权限列表）")
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('role:view')")
    public Result<RoleVos.RoleVO> get(@PathVariable Long id) {
        return Result.ok(roleService.get(id));
    }

    @Operation(summary = "新增角色")
    @PostMapping
    @PreAuthorize("hasAuthority('role:create')")
    public Result<RoleVos.RoleVO> create(@Valid @RequestBody RoleDtos.RoleCreateRequest request) {
        return Result.ok(roleService.create(request));
    }

    @Operation(summary = "修改角色名称与描述")
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('role:update')")
    public Result<RoleVos.RoleVO> update(@PathVariable Long id, @Valid @RequestBody RoleDtos.RoleUpdateRequest request) {
        return Result.ok(roleService.update(id, request));
    }

    @Operation(summary = "删除角色")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('role:delete')")
    public Result<Void> delete(@PathVariable Long id) {
        roleService.delete(id);
        return Result.ok();
    }

    @Operation(summary = "给角色分配权限（修改后立即生效）")
    @PutMapping("/{id}/permissions")
    @PreAuthorize("hasAuthority('role:assign-permission')")
    public Result<RoleVos.RoleVO> assignPermissions(@PathVariable Long id,
                                                    @Valid @RequestBody RoleDtos.AssignPermissionsRequest request) {
        return Result.ok(roleService.assignPermissions(id, request));
    }
}

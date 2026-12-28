package com.wzu.labreserve.controller;

import com.wzu.labreserve.common.Result;
import com.wzu.labreserve.service.RoleService;
import com.wzu.labreserve.vo.RoleVos;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "权限字典", description = "查询系统全部接口级权限（分配角色权限时使用）")
@RestController
@RequestMapping("/api/permissions")
public class PermissionController {

    private final RoleService roleService;

    public PermissionController(RoleService roleService) {
        this.roleService = roleService;
    }

    @Operation(summary = "查询全部权限（可按编码/名称关键字筛选）")
    @GetMapping
    @PreAuthorize("hasAnyAuthority('role:list', 'role:view', 'role:assign-permission')")
    public Result<List<RoleVos.PermissionVO>> list(@RequestParam(required = false) String keyword) {
        return Result.ok(roleService.listPermissions(keyword));
    }
}

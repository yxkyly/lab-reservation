package com.wzu.labreserve.controller;

import com.wzu.labreserve.common.PageResult;
import com.wzu.labreserve.common.Result;
import com.wzu.labreserve.dto.UserDtos;
import com.wzu.labreserve.service.UserService;
import com.wzu.labreserve.vo.UserVos;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag(name = "用户管理", description = "用户的增删改查、启用/禁用、分配角色")
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @Operation(summary = "分页查询用户（支持用户名/昵称关键字、状态筛选）")
    @GetMapping
    @PreAuthorize("hasAuthority('user:list')")
    public Result<PageResult<UserVos.UserVO>> page(@RequestParam(defaultValue = "0") int page,
                                                   @RequestParam(defaultValue = "10") int size,
                                                   @RequestParam(required = false) String keyword,
                                                   @RequestParam(required = false) Integer status) {
        return Result.ok(userService.page(page, size, keyword, status));
    }

    @Operation(summary = "查询用户详情")
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('user:view')")
    public Result<UserVos.UserVO> get(@PathVariable Long id) {
        return Result.ok(userService.get(id));
    }

    @Operation(summary = "新增用户")
    @PostMapping
    @PreAuthorize("hasAuthority('user:create')")
    public Result<UserVos.UserVO> create(@Valid @RequestBody UserDtos.UserCreateRequest request) {
        return Result.ok(userService.create(request));
    }

    @Operation(summary = "修改用户基本信息")
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('user:update')")
    public Result<UserVos.UserVO> update(@PathVariable Long id, @Valid @RequestBody UserDtos.UserUpdateRequest request) {
        return Result.ok(userService.update(id, request));
    }

    @Operation(summary = "删除用户")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('user:delete')")
    public Result<Void> delete(@PathVariable Long id) {
        userService.delete(id);
        return Result.ok();
    }

    @Operation(summary = "启用 / 禁用用户")
    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('user:status')")
    public Result<UserVos.UserVO> updateStatus(@PathVariable Long id, @Valid @RequestBody UserDtos.StatusRequest request) {
        return Result.ok(userService.updateStatus(id, request));
    }

    @Operation(summary = "给用户分配角色")
    @PutMapping("/{id}/roles")
    @PreAuthorize("hasAuthority('user:assign-role')")
    public Result<UserVos.UserVO> assignRoles(@PathVariable Long id, @Valid @RequestBody UserDtos.AssignRolesRequest request) {
        return Result.ok(userService.assignRoles(id, request));
    }
}

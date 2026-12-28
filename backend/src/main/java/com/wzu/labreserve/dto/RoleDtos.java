package com.wzu.labreserve.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public class RoleDtos {

    public record RoleCreateRequest(
            @NotBlank(message = "角色编码不能为空")
            @Pattern(regexp = "^[A-Z][A-Z0-9_]{1,29}$", message = "角色编码需为 2-30 位大写字母、数字或下划线，且以大写字母开头")
            String code,
            @NotBlank(message = "角色名称不能为空")
            @Size(max = 50, message = "角色名称不能超过 50 个字符")
            String name,
            @Size(max = 200, message = "角色描述不能超过 200 个字符")
            String description,
            List<Long> permissionIds
    ) {
    }

    public record RoleUpdateRequest(
            @NotBlank(message = "角色名称不能为空")
            @Size(max = 50, message = "角色名称不能超过 50 个字符")
            String name,
            @Size(max = 200, message = "角色描述不能超过 200 个字符")
            String description
    ) {
    }

    public record AssignPermissionsRequest(
            @NotNull(message = "权限列表不能为空")
            List<Long> permissionIds
    ) {
    }
}

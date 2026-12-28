package com.wzu.labreserve.dto;

import jakarta.validation.constraints.*;

import java.util.List;

public class UserDtos {

    public record UserCreateRequest(
            @NotBlank(message = "用户名不能为空")
            @Pattern(regexp = "^[A-Za-z0-9_]{4,20}$", message = "用户名需为 4-20 位字母、数字或下划线")
            String username,
            @NotBlank(message = "密码不能为空")
            @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{6,20}$", message = "密码需为 6-20 位且同时包含字母和数字")
            String password,
            @Size(max = 50, message = "昵称不能超过 50 个字符")
            String nickname,
            @Email(message = "邮箱格式不正确")
            @Size(max = 100, message = "邮箱不能超过 100 个字符")
            String email,
            List<Long> roleIds
    ) {
    }

    public record UserUpdateRequest(
            @Size(max = 50, message = "昵称不能超过 50 个字符")
            String nickname,
            @Email(message = "邮箱格式不正确")
            @Size(max = 100, message = "邮箱不能超过 100 个字符")
            String email
    ) {
    }

    public record StatusRequest(
            @NotNull(message = "状态不能为空")
            @Min(value = 0, message = "状态只能为 0（禁用）或 1（启用）")
            @Max(value = 1, message = "状态只能为 0（禁用）或 1（启用）")
            Integer status
    ) {
    }

    public record AssignRolesRequest(
            @NotNull(message = "角色列表不能为空")
            @Size(min = 1, message = "至少选择一个角色")
            List<Long> roleIds
    ) {
    }
}

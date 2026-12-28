package com.wzu.labreserve.vo;

import java.time.LocalDateTime;
import java.util.List;

public class RoleVos {

    public record PermissionVO(Long id, String code, String name, String description) {
    }

    public record RoleVO(Long id, String code, String name, String description,
                         List<PermissionVO> permissions, LocalDateTime createdAt) {
    }
}

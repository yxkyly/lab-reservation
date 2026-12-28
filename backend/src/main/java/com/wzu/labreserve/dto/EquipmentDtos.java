package com.wzu.labreserve.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class EquipmentDtos {

    public record EquipmentSaveRequest(
            @NotNull(message = "所属实验室不能为空")
            Long labId,
            @NotBlank(message = "设备编号不能为空")
            @Size(max = 50, message = "设备编号不能超过 50 个字符")
            String code,
            @NotBlank(message = "设备名称不能为空")
            @Size(max = 80, message = "设备名称不能超过 80 个字符")
            String name,
            @Size(max = 80, message = "设备型号不能超过 80 个字符")
            String model,
            @Pattern(regexp = "AVAILABLE|MAINTENANCE", message = "设备状态只能为 AVAILABLE 或 MAINTENANCE")
            String status
    ) {
    }
}

package com.wzu.labreserve.dto;

import jakarta.validation.constraints.*;

public class LabDtos {

    public record LabSaveRequest(
            @NotBlank(message = "实验室名称不能为空")
            @Size(max = 80, message = "实验室名称不能超过 80 个字符")
            String name,
            @NotBlank(message = "所在位置不能为空")
            @Size(max = 120, message = "所在位置不能超过 120 个字符")
            String location,
            @NotNull(message = "可容纳人数不能为空")
            @Min(value = 1, message = "可容纳人数至少为 1")
            @Max(value = 500, message = "可容纳人数不能超过 500")
            Integer capacity,
            @Size(max = 255, message = "简介不能超过 255 个字符")
            String description
    ) {
    }
}

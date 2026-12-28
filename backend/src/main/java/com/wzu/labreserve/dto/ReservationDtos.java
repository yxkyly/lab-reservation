package com.wzu.labreserve.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public class ReservationDtos {

    public record ReservationSaveRequest(
            @NotNull(message = "设备不能为空")
            Long equipmentId,
            @NotNull(message = "开始时间不能为空")
            @Future(message = "开始时间必须晚于当前时间")
            LocalDateTime startTime,
            @NotNull(message = "结束时间不能为空")
            @Future(message = "结束时间必须晚于当前时间")
            LocalDateTime endTime,
            @NotBlank(message = "使用用途不能为空")
            @Size(max = 200, message = "使用用途不能超过 200 个字符")
            String purpose
    ) {
    }

    public record AuditRequest(
            @NotNull(message = "审核结果不能为空")
            Boolean approved,
            @Size(max = 200, message = "审核意见不能超过 200 个字符")
            String comment
    ) {
    }
}

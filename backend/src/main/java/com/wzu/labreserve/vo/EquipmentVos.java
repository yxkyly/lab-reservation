package com.wzu.labreserve.vo;

import java.time.LocalDateTime;

public class EquipmentVos {

    public record EquipmentVO(Long id, Long labId, String labName, String code, String name, String model,
                              String status, LocalDateTime createdAt, LocalDateTime updatedAt) {
    }
}

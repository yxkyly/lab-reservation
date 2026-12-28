package com.wzu.labreserve.vo;

import java.time.LocalDateTime;

public class LabVos {

    public record LabVO(Long id, String name, String location, Integer capacity, String description,
                        LocalDateTime createdAt, LocalDateTime updatedAt) {
    }
}

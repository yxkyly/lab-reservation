package com.wzu.labreserve.vo;

import java.time.LocalDateTime;

public class ReservationVos {

    public record ReservationVO(Long id, Long userId, String username, String nickname,
                                Long equipmentId, String equipmentCode, String equipmentName,
                                Long labId, String labName,
                                LocalDateTime startTime, LocalDateTime endTime, String purpose,
                                String status, String statusText,
                                Long reviewerId, String reviewerName, String reviewComment,
                                LocalDateTime reviewTime,
                                LocalDateTime createdAt, LocalDateTime updatedAt) {
    }
}

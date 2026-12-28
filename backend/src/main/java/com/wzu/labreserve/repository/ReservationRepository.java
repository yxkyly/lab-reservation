package com.wzu.labreserve.repository;

import com.wzu.labreserve.entity.Reservation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    /**
     * 分页 + 多条件筛选：
     * status 状态筛选；userId 归属筛选；equipmentId 设备筛选；keyword 模糊匹配用途 / 设备名称编号 / 申请人
     */
    @Query("select r from Reservation r where "
            + "(:status is null or r.status = :status) "
            + "and (:userId is null or r.userId = :userId) "
            + "and (:equipmentId is null or r.equipmentId = :equipmentId) "
            + "and (:keyword is null "
            + "  or r.purpose like concat('%', :keyword, '%') "
            + "  or r.equipmentId in (select e.id from Equipment e where e.name like concat('%', :keyword, '%') "
            + "                        or e.code like concat('%', :keyword, '%')) "
            + "  or r.userId in (select u.id from User u where u.username like concat('%', :keyword, '%') "
            + "                  or u.nickname like concat('%', :keyword, '%'))) "
            + "order by r.id desc")
    Page<Reservation> search(@Param("status") String status,
                             @Param("userId") Long userId,
                             @Param("equipmentId") Long equipmentId,
                             @Param("keyword") String keyword,
                             Pageable pageable);

    /**
     * 同一设备在时间段内是否已有未结束的预约（PENDING / APPROVED / IN_USE）重叠
     */
    @Query("select count(r) > 0 from Reservation r where r.equipmentId = :equipmentId and r.id <> :excludeId "
            + "and r.status in ('PENDING','APPROVED','IN_USE') "
            + "and r.startTime < :endTime and r.endTime > :startTime")
    boolean hasOverlap(@Param("equipmentId") Long equipmentId,
                       @Param("excludeId") Long excludeId,
                       @Param("startTime") LocalDateTime startTime,
                       @Param("endTime") LocalDateTime endTime);

    boolean existsByUserId(Long userId);

    boolean existsByEquipmentId(Long equipmentId);

    boolean existsByLabId(Long labId);
}

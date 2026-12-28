package com.wzu.labreserve.repository;

import com.wzu.labreserve.entity.Equipment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EquipmentRepository extends JpaRepository<Equipment, Long> {

    boolean existsByCode(String code);

    boolean existsByCodeAndIdNot(String code, Long id);

    boolean existsByLabId(Long labId);

    @Query("select e from Equipment e where "
            + "(:keyword is null or e.name like concat('%', :keyword, '%') or e.code like concat('%', :keyword, '%')) "
            + "and (:labId is null or e.labId = :labId) "
            + "and (:status is null or e.status = :status)")
    Page<Equipment> search(@Param("keyword") String keyword,
                           @Param("labId") Long labId,
                           @Param("status") String status,
                           Pageable pageable);
}

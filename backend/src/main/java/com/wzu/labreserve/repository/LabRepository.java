package com.wzu.labreserve.repository;

import com.wzu.labreserve.entity.Lab;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LabRepository extends JpaRepository<Lab, Long> {

    boolean existsByName(String name);

    boolean existsByNameAndIdNot(String name, Long id);

    @Query("select l from Lab l where :keyword is null or l.name like concat('%', :keyword, '%') "
            + "or l.location like concat('%', :keyword, '%')")
    Page<Lab> search(@Param("keyword") String keyword, Pageable pageable);
}

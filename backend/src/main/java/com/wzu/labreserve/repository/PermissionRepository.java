package com.wzu.labreserve.repository;

import com.wzu.labreserve.entity.Permission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface PermissionRepository extends JpaRepository<Permission, Long> {

    List<Permission> findAllByOrderByIdAsc();

    @Query("select p from Permission p where :keyword is null or p.code like concat('%', :keyword, '%') "
            + "or p.name like concat('%', :keyword, '%') order by p.id asc")
    List<Permission> search(@Param("keyword") String keyword);

    List<Permission> findByCodeIn(Collection<String> codes);
}

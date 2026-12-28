package com.wzu.labreserve.repository;

import com.wzu.labreserve.entity.Role;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Long> {

    Optional<Role> findByCode(String code);

    boolean existsByCode(String code);

    @EntityGraph(attributePaths = {"permissions"})
    Optional<Role> findWithPermissionsByCode(String code);

    @EntityGraph(attributePaths = {"permissions"})
    Optional<Role> findWithPermissionsById(Long id);

    @Query("select r from Role r where (:keyword is null or r.code like concat('%', :keyword, '%') "
            + "or r.name like concat('%', :keyword, '%'))")
    Page<Role> search(@Param("keyword") String keyword, Pageable pageable);
}

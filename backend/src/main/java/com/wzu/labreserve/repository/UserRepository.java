package com.wzu.labreserve.repository;

import com.wzu.labreserve.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    @EntityGraph(attributePaths = {"roles", "roles.permissions"})
    Optional<User> findWithRolesByUsername(String username);

    @EntityGraph(attributePaths = {"roles", "roles.permissions"})
    Optional<User> findWithRolesById(Long id);

    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);

    @Query("select u from User u where (:keyword is null or u.username like concat('%', :keyword, '%') "
            + "or u.nickname like concat('%', :keyword, '%')) "
            + "and (:status is null or u.status = :status)")
    Page<User> search(@Param("keyword") String keyword, @Param("status") Integer status, Pageable pageable);

    @Query("select count(u) > 0 from User u join u.roles r where r.id = :roleId")
    boolean existsByRoleId(@Param("roleId") Long roleId);
}

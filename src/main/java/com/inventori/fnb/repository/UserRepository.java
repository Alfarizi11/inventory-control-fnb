package com.inventori.fnb.repository;

import com.inventori.fnb.entity.User;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    boolean existsByUsername(String username);
    List<User> findAllByOrderByUsernameAsc();

    @Query("select count(distinct u) from User u join u.roles role where role.name = :roleName")
    long countByRoleName(@Param("roleName") String roleName);
}

package com.exam.aiquiz.repository;

import com.exam.aiquiz.entity.User;
import com.exam.aiquiz.enums.RoleName;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    Optional<User> findByEmail(String email);
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);
    List<User> findByRole_Name(RoleName roleName);
    long countByRole_Name(RoleName roleName);

    @EntityGraph(attributePaths = {"role"})
    List<User> findAllByOrderByIdAsc();
}

package com.agrisense.user.repository;

import com.agrisense.user.entity.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    boolean existsByEmail(String email);

    @EntityGraph(attributePaths = "assignments.role")
    Optional<User> findByEmail(String email);

    @EntityGraph(attributePaths = "assignments.role")
    Optional<User> findWithRolesById(Long id);
}

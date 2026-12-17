package com.agrisense.user.repository;

import com.agrisense.user.entity.Role;
import com.agrisense.user.enums.RoleName;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Long> {
    Optional<Role> findByName(RoleName name);
}

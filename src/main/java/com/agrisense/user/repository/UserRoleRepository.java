package com.agrisense.user.repository;

import com.agrisense.user.entity.UserRole;
import com.agrisense.user.entity.UserRoleId;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRoleRepository extends JpaRepository<UserRole, UserRoleId> {}

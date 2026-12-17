package com.agrisense.user.dto;

import com.agrisense.user.enums.RoleName;
import com.agrisense.user.enums.UserStatus;
import java.util.Set;

public record UserProfile(Long userId, String firstName, String lastName, String email,
                          String mobileNumber, Set<RoleName> roles, UserStatus status) {}

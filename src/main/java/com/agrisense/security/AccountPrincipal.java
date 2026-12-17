package com.agrisense.security;

import com.agrisense.user.entity.User;
import com.agrisense.user.enums.UserStatus;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

public final class AccountPrincipal extends org.springframework.security.core.userdetails.User {
    private final Long userId;

    public AccountPrincipal(User user) {
        super(user.getEmail(), user.getPasswordHash(), user.getStatus() == UserStatus.ACTIVE,
                true, true, true, user.getAssignments().stream()
                        .map(a -> new SimpleGrantedAuthority("ROLE_" + a.getRole().getName())).toList());
        userId = user.getId();
    }

    public Long userId() {
        return userId;
    }
}

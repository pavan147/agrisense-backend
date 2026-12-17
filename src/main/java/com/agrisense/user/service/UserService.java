package com.agrisense.user.service;

import com.agrisense.security.AccountPrincipal;
import com.agrisense.user.dto.UserProfile;
import com.agrisense.user.enums.UserStatus;
import com.agrisense.user.mapper.UserMapper;
import com.agrisense.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService implements UserDetailsService {
    private final UserRepository users;
    private final UserMapper mapper;

    @Override
    public UserDetails loadUserByUsername(String email) {
        return users.findByEmail(email).map(AccountPrincipal::new)
                .orElseThrow(() -> new UsernameNotFoundException("Invalid credentials"));
    }

    public UserProfile activeProfile(Long id, String subject) {
        return users.findWithRolesById(id)
                .filter(user -> user.getStatus() == UserStatus.ACTIVE && user.getEmail().equals(subject))
                .map(mapper::profile)
                .orElseThrow(() -> new InvalidBearerTokenException("Invalid token"));
    }
}

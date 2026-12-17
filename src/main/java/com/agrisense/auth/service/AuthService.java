package com.agrisense.auth.service;

import com.agrisense.auth.dto.*;
import com.agrisense.common.Credentials;
import org.springframework.security.authentication.BadCredentialsException;
import com.agrisense.exception.DuplicateEmailException;
import com.agrisense.security.AccountPrincipal;
import com.agrisense.security.TokenService;
import com.agrisense.user.entity.User;
import com.agrisense.user.entity.UserRole;
import com.agrisense.user.enums.RoleName;
import com.agrisense.user.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository users;
    private final RoleRepository roles;
    private final UserRoleRepository assignments;
    private final PasswordEncoder passwords;
    private final AuthenticationManager authentication;
    private final TokenService tokens;

    @Transactional
    public RegisterResponse register(RegisterRequest request) {
        if (users.existsByEmail(request.email())) {
            throw new DuplicateEmailException();
        }
        var farmer = roles.findByName(RoleName.FARMER)
                .orElseThrow(() -> new IllegalStateException("Missing default role"));
        var user = new User(request.firstName().strip(), request.lastName().strip(),
                request.email(), request.mobileNumber(), passwords.encode(request.password()));
        try {
            users.saveAndFlush(user);
        } catch (DataIntegrityViolationException ex) {
            // MySQL duplicate key on the only unique business key of a new user.
            if (ex.getMostSpecificCause() instanceof java.sql.SQLException sql && sql.getErrorCode() == 1062) {
                throw new DuplicateEmailException();
            }
            throw ex;
        }
        assignments.save(new UserRole(user, farmer));
        return new RegisterResponse(user.getId(), "User registered successfully");
    }

    public LoginResponse login(LoginRequest request) {
        // Step 1. POST /api/v1/auth/login checks the password length before attempting login.
        if (!Credentials.validPassword(request.password())) {
            throw new BadCredentialsException("Invalid credentials");
        }
        // Step 2. Spring loads the account by email, checks its active status and verifies the password with BCrypt.
        var result = authentication.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(request.email(), request.password()));
        return tokens.issue((AccountPrincipal) result.getPrincipal());
    }
}


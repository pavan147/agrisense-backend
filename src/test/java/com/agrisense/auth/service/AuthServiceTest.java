package com.agrisense.auth.service;

import com.agrisense.auth.dto.RegisterRequest;
import com.agrisense.exception.DuplicateEmailException;
import com.agrisense.security.TokenService;
import com.agrisense.user.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class AuthServiceTest {
    private final UserRepository users = mock(UserRepository.class);
    private final RoleRepository roles = mock(RoleRepository.class);
    private final UserRoleRepository assignments = mock(UserRoleRepository.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);
    private final AuthService service = new AuthService(users, roles, assignments, encoder,
            mock(AuthenticationManager.class), mock(TokenService.class));
    private final RegisterRequest request = new RegisterRequest("Pavan", "Gawande", "9876543210",
            "  PAVAN@example.com ", "Example@123");

    @Test
    void rejectsNormalizedDuplicateBeforeHashing() {
        when(users.existsByEmail("pavan@example.com")).thenReturn(true);
        assertThrows(DuplicateEmailException.class, () -> service.register(request));
        verifyNoInteractions(roles, assignments, encoder);
    }

    @Test
    void missingFarmerRolePreventsRegistration() {
        assertThrows(IllegalStateException.class, () -> service.register(request));
        verifyNoInteractions(encoder, assignments);
        verify(users, never()).saveAndFlush(any());
    }
}

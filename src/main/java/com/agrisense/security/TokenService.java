package com.agrisense.security;

import com.agrisense.auth.dto.LoginResponse;
import com.agrisense.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.stereotype.Service;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class TokenService {
    private final JwtEncoder encoder;
    private final JwtSettings settings;
    private final UserService users;

    public LoginResponse issue(AccountPrincipal account) {
        // Step 3. After login succeeds, record when the token was issued.
        Instant now = Instant.now();
        // Step 4. Store email as the subject (sub), then include user ID, roles and expiry (exp).
        var claims = JwtClaimsSet.builder().issuer(settings.issuer()).subject(account.getUsername())
                .claim("userId", account.userId())
                .claim("authorities", account.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList())
                .issuedAt(now).expiresAt(now.plusSeconds(settings.expirationSeconds())).build();
        // Step 5. Sign the claims with HS256 to detect tampering. The claims remain readable.
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        var jwt = encoder.encode(JwtEncoderParameters.from(header, claims));
        // Step 6. Return the token and its lifetime in seconds. Login ends here.
        return new LoginResponse(jwt.getTokenValue(), "Bearer", settings.expirationSeconds());
    }

    public AbstractAuthenticationToken authenticate(Jwt jwt) {
        // Step 9. Spring has validated the JWT. Check that it contains a numeric user ID and a subject.
        if (!(jwt.getClaims().get("userId") instanceof Number id) || jwt.getSubject() == null) {
            throw new InvalidBearerTokenException("Invalid token");
        }
        // Step 10. UserService checks that the account still exists, is active and has the same email.
        var profile = users.activeProfile(id.longValue(), jwt.getSubject());
        // Step 11. Use current database roles so role changes take effect before the JWT expires.
        var authorities = profile.roles().stream().map(role -> new SimpleGrantedAuthority("ROLE_" + role)).toList();
        // Step 12. Spring puts this profile and its authorities (e.g. ROLE_FARMER) in the security context for this request.
        return UsernamePasswordAuthenticationToken.authenticated(profile, null, authorities);
    }
}

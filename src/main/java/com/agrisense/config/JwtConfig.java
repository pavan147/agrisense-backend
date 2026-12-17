package com.agrisense.config;

import com.agrisense.security.JwtSettings;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jwt.*;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.time.Instant;
import java.util.Base64;

@Configuration
@EnableConfigurationProperties(JwtSettings.class)
public class JwtConfig {
    @Bean
    SecretKey signingKey(JwtSettings settings) {
        byte[] bytes = Base64.getDecoder().decode(settings.secret());
        if (bytes.length < 32) {
            throw new IllegalArgumentException("JWT_SECRET requires at least 32 random bytes in Base64");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    JwtEncoder encoder(SecretKey key) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(key));
    }

    @Bean
    JwtDecoder decoder(SecretKey key, JwtSettings settings) {
        // Step 8. This decoder is configured at startup. It checks signature, issuer and expiry on each bearer request.
        var decoder = NimbusJwtDecoder.withSecretKey(key).build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(settings.issuer()),
                new JwtClaimValidator<Instant>("exp", exp -> exp != null && exp.isAfter(Instant.now()))));
        return decoder;
    }
}

package com.agrisense.auth.dto;

import com.agrisense.common.Credentials;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

public record LoginRequest(
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Schema(description = "Maximum 72 UTF-8 bytes",
                accessMode = Schema.AccessMode.WRITE_ONLY) String password) {
    public LoginRequest {
        email = Credentials.normalize(email);
    }

    @Override
    public String toString() {
        return "LoginRequest[redacted]";
    }
}


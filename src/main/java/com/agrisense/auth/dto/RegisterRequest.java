package com.agrisense.auth.dto;

import com.agrisense.common.Credentials;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

public record RegisterRequest(
        @NotBlank @Size(max = 100) String firstName,
        @NotBlank @Size(max = 100) String lastName,
        @NotBlank @Pattern(regexp = "[0-9]{10,15}") String mobileNumber,
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Schema(minLength = 8, description = "Maximum 72 UTF-8 bytes",
                accessMode = Schema.AccessMode.WRITE_ONLY) String password) {
    public RegisterRequest {
        email = Credentials.normalize(email);
    }

    @JsonIgnore
    @AssertTrue(message = "Use at least 8 characters and at most 72 UTF-8 bytes")
    public boolean isPasswordValid() {
        return Credentials.validPassword(password);
    }

    @Override
    public String toString() {
        return "RegisterRequest[redacted]";
    }
}

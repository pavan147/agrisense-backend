package com.agrisense.controller.user;

import com.agrisense.user.dto.UserProfile;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import com.agrisense.exception.ApiError;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.web.bind.annotation.*;

@RestController
public class UserController {
    @GetMapping("/api/v1/users/me")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Read the authenticated user's current profile")
    @ApiResponse(responseCode = "200", description = "Success",
            useReturnTypeSchema = true)
    @ApiResponse(responseCode = "401", description = "Unauthorized",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "403", description = "Access denied",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "500", description = "Server error",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public UserProfile me(@AuthenticationPrincipal UserProfile profile) {
        return profile;
    }
}

package com.agrisense.controller.backend;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class HealthController {

    @GetMapping("/health")
    @SecurityRequirement(name = "bearerAuth")
    public Map<String, String> health() {
        // Step 14. The request passed the security checks. Return HTTP 200 with the service status.
        return Map.of("status", "UP");
    }
}

package com.nces.taskmanager.model.dto.user;

import java.time.Instant;

public record TokenValidationResponseDto(
        boolean valid,
        String tokenType,
        String username,
        String role,
        Instant expiresAt
) {
}

package com.nces.taskmanager.model.dto.user;

import jakarta.validation.constraints.NotBlank;

public record TokenValidationRequestDto(
        @NotBlank(message = "Token is required")
        String token
) {
}

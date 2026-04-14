package com.nces.taskmanager.model.dto.user;

public record AuthResponseDto(
        String token,
        String refreshToken,
        UserResponseDto user
) {
}

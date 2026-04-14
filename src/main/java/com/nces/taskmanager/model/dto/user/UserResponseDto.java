package com.nces.taskmanager.model.dto.user;

import com.nces.taskmanager.model.entity.Role;

public record UserResponseDto(
        Long id,
        String username,
        String email,
        Role role
) {
}

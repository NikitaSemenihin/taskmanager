package com.nces.taskmanager.service;

import com.nces.taskmanager.model.dto.user.AuthResponseDto;
import com.nces.taskmanager.model.dto.user.LoginRequestDto;
import com.nces.taskmanager.model.dto.user.RefreshTokenRequestDto;
import com.nces.taskmanager.model.dto.user.RegisterRequestDto;
import com.nces.taskmanager.model.dto.user.TokenValidationRequestDto;
import com.nces.taskmanager.model.dto.user.TokenValidationResponseDto;
import com.nces.taskmanager.model.dto.user.UserResponseDto;

public interface AuthService {

    AuthResponseDto register(RegisterRequestDto request);

    AuthResponseDto login(LoginRequestDto request);

    AuthResponseDto refresh(RefreshTokenRequestDto request);

    TokenValidationResponseDto validate(TokenValidationRequestDto request);

    UserResponseDto getUserById(Long userId);
}

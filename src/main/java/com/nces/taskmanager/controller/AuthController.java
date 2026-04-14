package com.nces.taskmanager.controller;

import com.nces.taskmanager.model.dto.user.AuthResponseDto;
import com.nces.taskmanager.model.dto.user.LoginRequestDto;
import com.nces.taskmanager.model.dto.user.RefreshTokenRequestDto;
import com.nces.taskmanager.model.dto.user.RegisterRequestDto;
import com.nces.taskmanager.model.dto.user.TokenValidationRequestDto;
import com.nces.taskmanager.model.dto.user.TokenValidationResponseDto;
import com.nces.taskmanager.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponseDto register(@Valid @RequestBody RegisterRequestDto request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public AuthResponseDto login(@Valid @RequestBody LoginRequestDto request) {
        return authService.login(request);
    }

    @PostMapping("/refresh")
    public AuthResponseDto refresh(@Valid @RequestBody RefreshTokenRequestDto request) {
        return authService.refresh(request);
    }

    @PostMapping("/validate")
    public TokenValidationResponseDto validate(@Valid @RequestBody TokenValidationRequestDto request) {
        return authService.validate(request);
    }
}

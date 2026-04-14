package com.nces.taskmanager.service.impl;

import com.nces.taskmanager.exception.ConflictException;
import com.nces.taskmanager.exception.InvalidTokenException;
import com.nces.taskmanager.exception.ResourceNotFoundException;
import com.nces.taskmanager.model.dto.user.AuthResponseDto;
import com.nces.taskmanager.model.dto.user.LoginRequestDto;
import com.nces.taskmanager.model.dto.user.RefreshTokenRequestDto;
import com.nces.taskmanager.model.dto.user.RegisterRequestDto;
import com.nces.taskmanager.model.dto.user.TokenValidationRequestDto;
import com.nces.taskmanager.model.dto.user.TokenValidationResponseDto;
import com.nces.taskmanager.model.dto.user.UserResponseDto;
import com.nces.taskmanager.model.entity.Role;
import com.nces.taskmanager.model.entity.User;
import com.nces.taskmanager.repository.UserRepository;
import com.nces.taskmanager.security.JwtService;
import com.nces.taskmanager.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Override
    @Transactional
    public AuthResponseDto register(RegisterRequestDto request) {
        validateRegistrationUniqueness(request);

        User user = User.builder()
                .username(request.username())
                .email(request.email())
                .password(passwordEncoder.encode(request.password()))
                .role(Role.USER)
                .build();

        User savedUser;
        try {
            savedUser = userRepository.save(user);
        } catch (DataIntegrityViolationException ex) {
            throw new ConflictException("Username or email is already taken");
        }
        return buildAuthResponse(savedUser);
    }

    @Override
    public AuthResponseDto login(LoginRequestDto request) {
        User user = userRepository.findByUsername(request.username())
                .orElseThrow(() -> new BadCredentialsException("Invalid username or password"));

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new BadCredentialsException("Invalid username or password");
        }

        return buildAuthResponse(user);
    }

    @Override
    public AuthResponseDto refresh(RefreshTokenRequestDto request) {
        String refreshToken = request.refreshToken();

        if (!jwtService.isTokenValid(refreshToken)) {
            throw new InvalidTokenException("Invalid refresh token");
        }

        String username = jwtService.extractUsername(refreshToken);
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new InvalidTokenException("Invalid refresh token"));

        if (!jwtService.isRefreshTokenValid(refreshToken, user.getUsername())) {
            throw new InvalidTokenException("Invalid refresh token");
        }

        return buildAuthResponse(user);
    }

    @Override
    public TokenValidationResponseDto validate(TokenValidationRequestDto request) {
        String token = request.token();

        if (!jwtService.isTokenValid(token)) {
            return new TokenValidationResponseDto(false, null, null, null, null);
        }

        return new TokenValidationResponseDto(
                true,
                jwtService.extractTokenType(token),
                jwtService.extractUsername(token),
                jwtService.extractRole(token),
                jwtService.extractExpiration(token)
        );
    }

    @Override
    public UserResponseDto getUserById(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User with id=%d not found".formatted(userId)));

        return toUserResponse(user);
    }

    private void validateRegistrationUniqueness(RegisterRequestDto request) {
        if (userRepository.existsByUsername(request.username())) {
            throw new ConflictException("Username is already taken");
        }

        if (userRepository.existsByEmail(request.email())) {
            throw new ConflictException("Email is already taken");
        }
    }

    private UserResponseDto toUserResponse(User user) {
        return new UserResponseDto(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getRole()
        );
    }

    private AuthResponseDto buildAuthResponse(User user) {
        return new AuthResponseDto(
                jwtService.generateAccessToken(user),
                jwtService.generateRefreshToken(user),
                toUserResponse(user)
        );
    }
}

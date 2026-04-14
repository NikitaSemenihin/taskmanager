package com.nces.taskmanager.service.impl;

import com.nces.taskmanager.exception.ConflictException;
import com.nces.taskmanager.model.dto.user.AuthResponseDto;
import com.nces.taskmanager.model.dto.user.LoginRequestDto;
import com.nces.taskmanager.model.dto.user.RefreshTokenRequestDto;
import com.nces.taskmanager.model.dto.user.RegisterRequestDto;
import com.nces.taskmanager.model.dto.user.TokenValidationRequestDto;
import com.nces.taskmanager.model.entity.Role;
import com.nces.taskmanager.model.entity.User;
import com.nces.taskmanager.repository.UserRepository;
import com.nces.taskmanager.security.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthServiceImpl authService;

    @Test
    void registerShouldCreateUserWithEncodedPasswordAndReturnToken() {
        RegisterRequestDto request = new RegisterRequestDto("alice", "alice@example.com", "secret123");

        when(userRepository.existsByUsername("alice")).thenReturn(false);
        when(userRepository.existsByEmail("alice@example.com")).thenReturn(false);
        when(passwordEncoder.encode("secret123")).thenReturn("encoded-password");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(1L);
            return user;
        });
        when(jwtService.generateAccessToken(any(User.class))).thenReturn("jwt-token");
        when(jwtService.generateRefreshToken(any(User.class))).thenReturn("refresh-token");

        AuthResponseDto response = authService.register(request);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());

        User savedUser = userCaptor.getValue();
        assertEquals("alice", savedUser.getUsername());
        assertEquals("alice@example.com", savedUser.getEmail());
        assertEquals("encoded-password", savedUser.getPassword());
        assertEquals(Role.USER, savedUser.getRole());

        assertEquals("jwt-token", response.token());
        assertEquals("refresh-token", response.refreshToken());
        assertEquals("alice", response.user().username());
        assertEquals("alice@example.com", response.user().email());
        assertEquals(Role.USER, response.user().role());
    }

    @Test
    void registerShouldFailWhenUsernameAlreadyExists() {
        RegisterRequestDto request = new RegisterRequestDto("alice", "alice@example.com", "secret123");
        when(userRepository.existsByUsername("alice")).thenReturn(true);

        ConflictException exception = assertThrows(
                ConflictException.class,
                () -> authService.register(request)
        );

        assertEquals("Username is already taken", exception.getMessage());
    }

    @Test
    void registerShouldTranslateDuplicateConstraintViolation() {
        RegisterRequestDto request = new RegisterRequestDto("alice", "alice@example.com", "secret123");

        when(userRepository.existsByUsername("alice")).thenReturn(false);
        when(userRepository.existsByEmail("alice@example.com")).thenReturn(false);
        when(passwordEncoder.encode("secret123")).thenReturn("encoded-password");
        when(userRepository.save(any(User.class))).thenThrow(new DataIntegrityViolationException("duplicate key"));

        ConflictException exception = assertThrows(
                ConflictException.class,
                () -> authService.register(request)
        );

        assertEquals("Username or email is already taken", exception.getMessage());
    }

    @Test
    void loginShouldFailWhenPasswordDoesNotMatch() {
        LoginRequestDto request = new LoginRequestDto("alice", "wrong-password");
        User user = User.builder()
                .id(1L)
                .username("alice")
                .email("alice@example.com")
                .password("encoded-password")
                .role(Role.USER)
                .build();

        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong-password", "encoded-password")).thenReturn(false);

        BadCredentialsException exception = assertThrows(
                BadCredentialsException.class,
                () -> authService.login(request)
        );

        assertEquals("Invalid username or password", exception.getMessage());
    }

    @Test
    void loginShouldReturnTokenWhenCredentialsAreValid() {
        LoginRequestDto request = new LoginRequestDto("alice", "secret123");
        User user = User.builder()
                .id(1L)
                .username("alice")
                .email("alice@example.com")
                .password("encoded-password")
                .role(Role.USER)
                .build();

        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("secret123", "encoded-password")).thenReturn(true);
        when(jwtService.generateAccessToken(user)).thenReturn("jwt-token");
        when(jwtService.generateRefreshToken(user)).thenReturn("refresh-token");

        AuthResponseDto response = authService.login(request);

        assertEquals("jwt-token", response.token());
        assertEquals("refresh-token", response.refreshToken());
        assertEquals(1L, response.user().id());
        assertTrue(response.user().role() == Role.USER);
    }

    @Test
    void refreshShouldReturnNewTokenPairWhenRefreshTokenIsValid() {
        User user = User.builder()
                .id(1L)
                .username("alice")
                .email("alice@example.com")
                .password("encoded-password")
                .role(Role.USER)
                .build();

        when(jwtService.isTokenValid("refresh-token")).thenReturn(true);
        when(jwtService.extractUsername("refresh-token")).thenReturn("alice");
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(user));
        when(jwtService.isRefreshTokenValid("refresh-token", "alice")).thenReturn(true);
        when(jwtService.generateAccessToken(user)).thenReturn("new-access-token");
        when(jwtService.generateRefreshToken(user)).thenReturn("new-refresh-token");

        AuthResponseDto response = authService.refresh(new RefreshTokenRequestDto("refresh-token"));

        assertEquals("new-access-token", response.token());
        assertEquals("new-refresh-token", response.refreshToken());
        assertEquals("alice", response.user().username());
    }

    @Test
    void validateShouldReturnInvalidResponseForBrokenToken() {
        when(jwtService.isTokenValid("broken-token")).thenReturn(false);

        var response = authService.validate(new TokenValidationRequestDto("broken-token"));

        assertEquals(false, response.valid());
        assertEquals(null, response.tokenType());
        assertEquals(null, response.username());
    }
}

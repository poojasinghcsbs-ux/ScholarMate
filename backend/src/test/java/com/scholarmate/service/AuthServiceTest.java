package com.scholarmate.service;

import com.scholarmate.dto.AuthResponse;
import com.scholarmate.dto.LoginRequest;
import com.scholarmate.dto.SignupRequest;
import com.scholarmate.dto.UserResponse;
import com.scholarmate.entity.User;
import com.scholarmate.exception.DuplicateEmailException;
import com.scholarmate.exception.InvalidCredentialsException;
import com.scholarmate.repository.UserRepository;
import com.scholarmate.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    private User sampleUser;

    @BeforeEach
    void setUp() {
        sampleUser = new User("Test Student", "student@example.com", "hashed_password_123");
        sampleUser.setId(1L);
    }

    @Test
    @DisplayName("Signup successfully creates user, hashes password, and returns safe UserResponse")
    void signup_Success() {
        SignupRequest request = new SignupRequest("Test Student", "student@example.com", "Secret123");

        when(userRepository.existsByEmail("student@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Secret123")).thenReturn("hashed_password_123");
        when(userRepository.save(any(User.class))).thenReturn(sampleUser);

        UserResponse response = authService.signup(request);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("Test Student", response.getFullName());
        assertEquals("student@example.com", response.getEmail());

        verify(passwordEncoder).encode("Secret123");
        verify(userRepository).save(any(User.class));
    }

    @Test
    @DisplayName("Signup with existing email throws DuplicateEmailException")
    void signup_DuplicateEmail_ThrowsException() {
        SignupRequest request = new SignupRequest("Test Student", "student@example.com", "Secret123");

        when(userRepository.existsByEmail("student@example.com")).thenReturn(true);

        assertThrows(DuplicateEmailException.class, () -> authService.signup(request));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    @DisplayName("Login with valid credentials generates JWT and returns AuthResponse")
    void login_Success() {
        LoginRequest request = new LoginRequest("student@example.com", "Secret123");

        when(userRepository.findByEmail("student@example.com")).thenReturn(Optional.of(sampleUser));
        when(passwordEncoder.matches("Secret123", "hashed_password_123")).thenReturn(true);
        when(jwtService.generateToken("student@example.com")).thenReturn("mocked.jwt.token");

        AuthResponse response = authService.login(request);

        assertNotNull(response);
        assertEquals("mocked.jwt.token", response.getToken());
        assertEquals("Bearer", response.getTokenType());
        assertNotNull(response.getUser());
        assertEquals(1L, response.getUser().getId());
        assertEquals("student@example.com", response.getUser().getEmail());
    }

    @Test
    @DisplayName("Login with wrong password throws InvalidCredentialsException")
    void login_WrongPassword_ThrowsException() {
        LoginRequest request = new LoginRequest("student@example.com", "WrongPassword");

        when(userRepository.findByEmail("student@example.com")).thenReturn(Optional.of(sampleUser));
        when(passwordEncoder.matches("WrongPassword", "hashed_password_123")).thenReturn(false);

        assertThrows(InvalidCredentialsException.class, () -> authService.login(request));
        verify(jwtService, never()).generateToken(anyString());
    }

    @Test
    @DisplayName("Login with non-existent email throws InvalidCredentialsException without revealing details")
    void login_UserNotFound_ThrowsException() {
        LoginRequest request = new LoginRequest("unknown@example.com", "Secret123");

        when(userRepository.findByEmail("unknown@example.com")).thenReturn(Optional.empty());

        assertThrows(InvalidCredentialsException.class, () -> authService.login(request));
        verify(passwordEncoder, never()).matches(anyString(), anyString());
    }

    @Test
    @DisplayName("getCurrentUser returns safe UserResponse when user exists")
    void getCurrentUser_Success() {
        when(userRepository.findByEmail("student@example.com")).thenReturn(Optional.of(sampleUser));

        UserResponse response = authService.getCurrentUser("student@example.com");

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("Test Student", response.getFullName());
        assertEquals("student@example.com", response.getEmail());
    }

    @Test
    @DisplayName("getCurrentUser throws InvalidCredentialsException when user not found")
    void getCurrentUser_NotFound_ThrowsException() {
        when(userRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());

        assertThrows(InvalidCredentialsException.class, () -> authService.getCurrentUser("missing@example.com"));
    }
}

package com.scholarmate.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.scholarmate.dto.AuthResponse;
import com.scholarmate.dto.LoginRequest;
import com.scholarmate.dto.SignupRequest;
import com.scholarmate.dto.UserResponse;
import com.scholarmate.exception.DuplicateEmailException;
import com.scholarmate.exception.GlobalExceptionHandler;
import com.scholarmate.exception.InvalidCredentialsException;
import com.scholarmate.exception.TooManyAttemptsException;
import com.scholarmate.service.AuthService;
import java.security.Principal;
import java.time.Instant;
import java.util.Collections;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    private MockMvc mockMvc;

    private ObjectMapper objectMapper;

    @Mock
    private AuthService authService;

    @InjectMocks
    private AuthController authController;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        mockMvc = MockMvcBuilders
                .standaloneSetup(authController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("POST /api/auth/signup returns 201 Created and safe UserResponse")
    void signup_ValidRequest_Returns201() throws Exception {
        SignupRequest request = new SignupRequest("Jane Doe", "jane@example.com", "Password123");
        UserResponse response = new UserResponse(1L, "Jane Doe", "jane@example.com", "STUDENT");

        when(authService.signup(any(SignupRequest.class), anyString())).thenReturn(response);

        mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.fullName").value("Jane Doe"))
                .andExpect(jsonPath("$.email").value("jane@example.com"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    @DisplayName("POST /api/auth/signup with invalid fields returns 400 Bad Request with field errors")
    void signup_InvalidRequest_Returns400() throws Exception {
        SignupRequest invalidRequest = new SignupRequest("", "invalid-email", "123");

        mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.validationErrors.email").exists())
                .andExpect(jsonPath("$.validationErrors.fullName").exists())
                .andExpect(jsonPath("$.validationErrors.password").exists());
    }

    @Test
    @DisplayName("POST /api/auth/signup with duplicate email returns 409 Conflict")
    void signup_DuplicateEmail_Returns409() throws Exception {
        SignupRequest request = new SignupRequest("Jane Doe", "duplicate@example.com", "Password123");

        when(authService.signup(any(SignupRequest.class), anyString()))
                .thenThrow(new DuplicateEmailException("An account with this email already exists. Try logging in."));

        mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").value("An account with this email already exists. Try logging in."));
    }

    @Test
    @DisplayName("POST /api/auth/login returns 200 OK with JWT token and safe user info")
    void login_ValidCredentials_Returns200() throws Exception {
        LoginRequest request = new LoginRequest("jane@example.com", "Password123");
        UserResponse user = new UserResponse(1L, "Jane Doe", "jane@example.com", "STUDENT");
        AuthResponse response = new AuthResponse("jwt.sample.token", Instant.parse("2026-12-19T10:00:00Z"), user);

        when(authService.login(any(LoginRequest.class), anyString())).thenReturn(response);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt.sample.token"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.user.role").value("STUDENT"))
                .andExpect(jsonPath("$.user.id").value(1))
                .andExpect(jsonPath("$.user.email").value("jane@example.com"))
                .andExpect(jsonPath("$.user.password").doesNotExist());
    }

    @Test
    @DisplayName("POST /api/auth/login with wrong credentials returns 401 Unauthorized")
    void login_InvalidCredentials_Returns401() throws Exception {
        LoginRequest request = new LoginRequest("jane@example.com", "WrongPassword");

        when(authService.login(any(LoginRequest.class), anyString()))
                .thenThrow(new InvalidCredentialsException("Incorrect email or password."));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.message").value("Incorrect email or password."));
    }

    @Test
    @DisplayName("GET /api/auth/me returns current user info when authenticated")
    void getCurrentUser_Authenticated_Returns200() throws Exception {
        UserResponse response = new UserResponse(1L, "Jane Doe", "jane@example.com", "STUDENT");
        when(authService.getCurrentUser("jane@example.com")).thenReturn(response);

        Principal principal = new UsernamePasswordAuthenticationToken("jane@example.com", null, Collections.emptyList());

        mockMvc.perform(get("/api/auth/me").principal(principal))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.fullName").value("Jane Doe"))
                .andExpect(jsonPath("$.email").value("jane@example.com"));
    }

    @Test
    @DisplayName("POST /api/auth/signup with a password that has no number returns 400")
    void signup_PasswordWithoutNumber_Returns400() throws Exception {
        SignupRequest request = new SignupRequest("Jane Doe", "jane@example.com", "onlyletters");

        mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.password")
                        .value("Password must contain at least one letter and one number"));
    }

    @Test
    @DisplayName("POST /api/auth/login with a broken JSON body returns 400, not 500")
    void login_MalformedJson_Returns400() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("The request body is missing or is not valid JSON."));
    }

    @Test
    @DisplayName("POST /api/auth/login when locked returns 429 with Retry-After")
    void login_Locked_Returns429() throws Exception {
        when(authService.login(any(LoginRequest.class), anyString()))
                .thenThrow(new TooManyAttemptsException("Too many incorrect passwords.", 900));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("jane@example.com", "Wrong123"))))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string("Retry-After", "900"));
    }
}

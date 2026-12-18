package com.scholarmate.service;

import com.scholarmate.dto.AuthResponse;
import com.scholarmate.dto.LoginRequest;
import com.scholarmate.dto.SignupRequest;
import com.scholarmate.dto.UserResponse;
import com.scholarmate.entity.Role;
import com.scholarmate.entity.User;
import com.scholarmate.exception.DuplicateEmailException;
import com.scholarmate.exception.InvalidCredentialsException;
import com.scholarmate.exception.TooManyAttemptsException;
import com.scholarmate.entity.StudentProfile;
import com.scholarmate.repository.StudentProfileRepository;
import com.scholarmate.repository.UserRepository;
import com.scholarmate.security.JwtService;
import com.scholarmate.security.RequestRateLimiter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AuthServiceTest {

    private static final String IP = "203.0.113.7";
    private static final String TEST_SECRET = "dGVzdC1vbmx5LXNlY3JldC1mb3ItdW5pdC10ZXN0cy0xMjM0NTY3ODkw";

    private final MutableClock clock = new MutableClock(Instant.parse("2026-12-18T10:00:00Z"));
    /** Low cost factor keeps the tests fast; production uses the default. */
    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private UserRepository users;
    private StudentProfileRepository profiles;
    private AuthService auth;
    private User student;

    @BeforeEach
    void setUp() {
        users = mock(UserRepository.class);
        when(users.save(any(User.class))).thenAnswer(call -> call.getArgument(0));
        profiles = mock(StudentProfileRepository.class);
        JwtService jwt = new JwtService(TEST_SECRET, 3_600_000);
        auth = new AuthService(users, profiles, encoder, jwt, new RequestRateLimiter(clock), clock);

        student = new User("Riya Sharma", "riya@example.com", encoder.encode("Secret123"));
        student.setId(1L);
        when(users.findByEmail("riya@example.com")).thenReturn(Optional.of(student));
    }

    @Test
    @DisplayName("Signup stores a hash, lower-cases the email and makes a student")
    void signupCreatesStudent() {
        when(users.existsByEmail("new@example.com")).thenReturn(false);

        UserResponse created = auth.signup(new SignupRequest("  Asha Verma ", " New@Example.com ", "Secret123"), IP);

        assertEquals("Asha Verma", created.getFullName());
        assertEquals("new@example.com", created.getEmail());
        assertEquals("STUDENT", created.getRole());
        verify(users).save(argThat(u -> encoder.matches("Secret123", u.getPassword())
                && !u.getPassword().equals("Secret123")));
        verify(profiles).save(argThat((StudentProfile p) -> p.getUser().getEmail().equals("new@example.com")));
    }

    @Test
    @DisplayName("Signup with an email that already has an account is refused")
    void signupDuplicateEmail() {
        when(users.existsByEmail("riya@example.com")).thenReturn(true);

        assertThrows(DuplicateEmailException.class,
                () -> auth.signup(new SignupRequest("Riya", "riya@example.com", "Secret123"), IP));
        verify(users, never()).save(any());
        verify(profiles, never()).save(any());
    }

    @Test
    @DisplayName("More than 10 signups an hour from one IP are refused")
    void signupLimitPerIp() {
        when(users.existsByEmail(anyString())).thenReturn(false);
        for (int i = 0; i < AuthService.SIGNUPS_PER_IP; i++) {
            auth.signup(new SignupRequest("Student " + i, "s" + i + "@example.com", "Secret123"), IP);
        }
        assertThrows(TooManyAttemptsException.class,
                () -> auth.signup(new SignupRequest("One more", "late@example.com", "Secret123"), IP));
    }

    @Test
    @DisplayName("Correct password returns a token, its expiry and the user's role")
    void loginSuccess() {
        AuthResponse response = auth.login(new LoginRequest("Riya@Example.com", "Secret123"), IP);

        assertFalse(response.getToken().isBlank());
        assertEquals("Bearer", response.getTokenType());
        assertEquals(clock.instant().plusSeconds(3600), response.getExpiresAt());
        assertEquals("STUDENT", response.getUser().getRole());
    }

    @Test
    @DisplayName("Admins get the ADMIN role in the login response")
    void loginAsAdmin() {
        student.setRole(Role.ADMIN);
        assertEquals("ADMIN", auth.login(new LoginRequest("riya@example.com", "Secret123"), IP).getUser().getRole());
    }

    @Test
    @DisplayName("Wrong password and unknown email give the same message")
    void wrongPasswordAndUnknownEmailLookAlike() {
        when(users.findByEmail("nobody@example.com")).thenReturn(Optional.empty());

        var wrong = assertThrows(InvalidCredentialsException.class,
                () -> auth.login(new LoginRequest("riya@example.com", "Wrong123"), IP));
        var unknown = assertThrows(InvalidCredentialsException.class,
                () -> auth.login(new LoginRequest("nobody@example.com", "Wrong123"), IP));

        assertEquals(wrong.getMessage(), unknown.getMessage());
        assertEquals(1, student.getFailedLoginAttempts());
    }

    @Test
    @DisplayName("Five wrong passwords lock the account for 15 minutes, even for the right password")
    void lockoutAfterFiveFailures() {
        for (int i = 1; i < AuthService.MAX_FAILED_LOGINS; i++) {
            assertThrows(InvalidCredentialsException.class,
                    () -> auth.login(new LoginRequest("riya@example.com", "Wrong123"), IP));
        }
        var locked = assertThrows(TooManyAttemptsException.class,
                () -> auth.login(new LoginRequest("riya@example.com", "Wrong123"), IP));
        assertEquals(15 * 60, locked.getRetryAfterSeconds());

        clock.advance(Duration.ofMinutes(14));
        assertThrows(TooManyAttemptsException.class,
                () -> auth.login(new LoginRequest("riya@example.com", "Secret123"), IP));

        clock.advance(Duration.ofMinutes(2));
        assertNotNull(auth.login(new LoginRequest("riya@example.com", "Secret123"), IP).getToken());
        assertEquals(0, student.getFailedLoginAttempts());
        assertNull(student.getLockedUntil());
    }

    @Test
    @DisplayName("A successful login resets the wrong-password count")
    void successResetsFailures() {
        assertThrows(InvalidCredentialsException.class,
                () -> auth.login(new LoginRequest("riya@example.com", "Wrong123"), IP));
        auth.login(new LoginRequest("riya@example.com", "Secret123"), IP);
        assertEquals(0, student.getFailedLoginAttempts());
    }

    @Test
    @DisplayName("More than 30 logins in 15 minutes from one IP are refused")
    void loginLimitPerIp() {
        for (int i = 0; i < AuthService.LOGINS_PER_IP; i++) {
            auth.login(new LoginRequest("riya@example.com", "Secret123"), IP);
        }
        assertThrows(TooManyAttemptsException.class,
                () -> auth.login(new LoginRequest("riya@example.com", "Secret123"), IP));
        assertNotNull(auth.login(new LoginRequest("riya@example.com", "Secret123"), "198.51.100.9").getToken());
    }

    @Test
    @DisplayName("Current user is looked up by the email in the token")
    void currentUser() {
        assertEquals("Riya Sharma", auth.getCurrentUser("riya@example.com").getFullName());
        when(users.findByEmail("gone@example.com")).thenReturn(Optional.empty());
        assertThrows(InvalidCredentialsException.class, () -> auth.getCurrentUser("gone@example.com"));
    }

    /** A clock the test can move forward. */
    static final class MutableClock extends Clock {
        private Instant now;

        MutableClock(Instant start) {
            this.now = start;
        }

        void advance(Duration by) {
            now = now.plus(by);
        }

        @Override
        public Instant instant() {
            return now;
        }

        @Override
        public java.time.ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }
    }
}

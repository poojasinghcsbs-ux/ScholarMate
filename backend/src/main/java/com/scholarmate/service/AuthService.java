package com.scholarmate.service;

import com.scholarmate.dto.AuthResponse;
import com.scholarmate.dto.LoginRequest;
import com.scholarmate.dto.SignupRequest;
import com.scholarmate.dto.UserResponse;
import com.scholarmate.entity.StudentProfile;
import com.scholarmate.entity.User;
import com.scholarmate.exception.DuplicateEmailException;
import com.scholarmate.exception.InvalidCredentialsException;
import com.scholarmate.exception.TooManyAttemptsException;
import com.scholarmate.repository.StudentProfileRepository;
import com.scholarmate.repository.UserRepository;
import com.scholarmate.security.JwtService;
import com.scholarmate.security.RequestRateLimiter;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;

@Service
public class AuthService {

    /** Wrong passwords in a row before an account is locked. */
    static final int MAX_FAILED_LOGINS = 5;
    static final Duration LOCK_DURATION = Duration.ofMinutes(15);

    /** Per client IP, across all accounts: stops one address guessing many accounts. */
    static final int LOGINS_PER_IP = 30;
    static final Duration LOGIN_IP_WINDOW = Duration.ofMinutes(15);
    static final int SIGNUPS_PER_IP = 10;
    static final Duration SIGNUP_IP_WINDOW = Duration.ofHours(1);

    private static final String INVALID_LOGIN = "Incorrect email or password.";

    private final UserRepository userRepository;
    private final StudentProfileRepository profileRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RequestRateLimiter rateLimiter;
    private final Clock clock;

    /**
     * Compared against when the email is unknown, so a login for an unknown email takes as
     * long as one with a wrong password and does not reveal which emails have accounts.
     */
    private final String unknownUserHash;

    public AuthService(UserRepository userRepository,
                       StudentProfileRepository profileRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       RequestRateLimiter rateLimiter,
                       Clock clock) {
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.rateLimiter = rateLimiter;
        this.clock = clock;
        this.unknownUserHash = passwordEncoder.encode("unknown-user-placeholder");
    }

    @Transactional
    public UserResponse signup(SignupRequest request, String clientIp) {
        long wait = rateLimiter.tryAcquire("signup:" + clientIp, SIGNUPS_PER_IP, SIGNUP_IP_WINDOW);
        if (wait > 0) {
            throw new TooManyAttemptsException(
                    "Too many accounts created from this network. Try again later.", wait);
        }
        String email = normalizeEmail(request.getEmail());
        if (userRepository.existsByEmail(email)) {
            throw new DuplicateEmailException("An account with this email already exists. Try logging in.");
        }
        User user = new User(request.getFullName().trim(), email, passwordEncoder.encode(request.getPassword()));
        user = userRepository.save(user);
        // Every student starts with an empty profile, filled in on the Profile page.
        profileRepository.save(new StudentProfile(user));
        return UserResponse.from(user);
    }

    /**
     * Failed attempts are saved even though the method ends with an exception, hence
     * {@code noRollbackFor}.
     */
    @Transactional(noRollbackFor = {InvalidCredentialsException.class, TooManyAttemptsException.class})
    public AuthResponse login(LoginRequest request, String clientIp) {
        long wait = rateLimiter.tryAcquire("login:" + clientIp, LOGINS_PER_IP, LOGIN_IP_WINDOW);
        if (wait > 0) {
            throw new TooManyAttemptsException(
                    "Too many login attempts from this network. Try again in " + minutes(wait) + ".", wait);
        }

        User user = userRepository.findByEmail(normalizeEmail(request.getEmail())).orElse(null);
        if (user == null) {
            passwordEncoder.matches(request.getPassword(), unknownUserHash);
            throw new InvalidCredentialsException(INVALID_LOGIN);
        }

        Instant now = clock.instant();
        if (user.isLockedAt(now)) {
            long seconds = Duration.between(now, user.getLockedUntil()).toSeconds();
            throw new TooManyAttemptsException(lockedMessage(seconds), seconds);
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            int failures = user.getFailedLoginAttempts() + 1;
            if (failures >= MAX_FAILED_LOGINS) {
                user.setFailedLoginAttempts(0);
                user.setLockedUntil(now.plus(LOCK_DURATION));
                userRepository.save(user);
                throw new TooManyAttemptsException(lockedMessage(LOCK_DURATION.toSeconds()),
                        LOCK_DURATION.toSeconds());
            }
            user.setFailedLoginAttempts(failures);
            userRepository.save(user);
            throw new InvalidCredentialsException(INVALID_LOGIN);
        }

        if (user.getFailedLoginAttempts() > 0 || user.getLockedUntil() != null) {
            user.setFailedLoginAttempts(0);
            user.setLockedUntil(null);
            userRepository.save(user);
        }
        String token = jwtService.generateToken(user.getEmail());
        Instant expiresAt = now.plusMillis(jwtService.getExpirationMs());
        return new AuthResponse(token, expiresAt, UserResponse.from(user));
    }

    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(String email) {
        User user = userRepository.findByEmail(normalizeEmail(email))
                .orElseThrow(() -> new InvalidCredentialsException("Your account no longer exists."));
        return UserResponse.from(user);
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static String lockedMessage(long seconds) {
        return "Too many incorrect passwords. For your security, this account is locked. Try again in "
                + minutes(seconds) + ".";
    }

    private static String minutes(long seconds) {
        long minutes = Math.max(1, (seconds + 59) / 60);
        return minutes == 1 ? "1 minute" : minutes + " minutes";
    }
}

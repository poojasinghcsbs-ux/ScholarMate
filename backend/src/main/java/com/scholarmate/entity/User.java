package com.scholarmate.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDateTime;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    /** BCrypt hash, never the plain password. */
    @Column(nullable = false, length = 255)
    private String password;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private Role role = Role.STUDENT;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /** Wrong passwords in a row since the last successful login. */
    @Column(name = "failed_login_attempts", nullable = false)
    private int failedLoginAttempts;

    /** Logins are refused until this moment after too many wrong passwords. */
    // What the student gets by email; in-app notifications are always on.
    @Column(name = "email_deadline_reminders", nullable = false)
    private boolean emailDeadlineReminders = true;

    @Column(name = "email_new_matches", nullable = false)
    private boolean emailNewMatches = true;

    @Column(name = "email_renewal_reminders", nullable = false)
    private boolean emailRenewalReminders = true;

    @Column(name = "email_status_updates", nullable = false)
    private boolean emailStatusUpdates = true;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    public User() {
    }

    public User(String fullName, String email, String password) {
        this.fullName = fullName;
        this.email = email;
        this.password = password;
        this.role = Role.STUDENT;
    }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    public boolean isLockedAt(Instant now) {
        return lockedUntil != null && lockedUntil.isAfter(now);
    }

    public int getFailedLoginAttempts() {
        return failedLoginAttempts;
    }

    public void setFailedLoginAttempts(int failedLoginAttempts) {
        this.failedLoginAttempts = failedLoginAttempts;
    }

    public Instant getLockedUntil() {
        return lockedUntil;
    }

    public void setLockedUntil(Instant lockedUntil) {
        this.lockedUntil = lockedUntil;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public boolean isEmailDeadlineReminders() { return emailDeadlineReminders; }
    public void setEmailDeadlineReminders(boolean value) { this.emailDeadlineReminders = value; }
    public boolean isEmailNewMatches() { return emailNewMatches; }
    public void setEmailNewMatches(boolean value) { this.emailNewMatches = value; }
    public boolean isEmailRenewalReminders() { return emailRenewalReminders; }
    public void setEmailRenewalReminders(boolean value) { this.emailRenewalReminders = value; }
    public boolean isEmailStatusUpdates() { return emailStatusUpdates; }
    public void setEmailStatusUpdates(boolean value) { this.emailStatusUpdates = value; }

    /** Whether the student wants this kind of notification by email. */
    public boolean wantsEmail(NotificationType type) {
        return switch (type) {
            case DEADLINE -> emailDeadlineReminders;
            case NEW_MATCH -> emailNewMatches;
            case RENEWAL -> emailRenewalReminders;
            case STATUS -> emailStatusUpdates;
        };
    }
}

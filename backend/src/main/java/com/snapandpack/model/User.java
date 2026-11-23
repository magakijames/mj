package com.snapandpack.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

/** One account: a customer or a member of staff. Maps to the "users" table. */
@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false)
    private String name;

    /** Always stored in lower case. */
    @Column(name = "email", nullable = false, unique = true)
    private String email;

    /** The password after one-way hashing. The real password is never stored. */
    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false)
    private Role role;

    /** False once the admin has switched the account off. */
    @Column(name = "active", nullable = false)
    private boolean active = true;

    /** Wrong passwords in a row since the last successful sign-in. */
    @Column(name = "failed_logins", nullable = false)
    private int failedLogins;

    /** While this time (UTC) is in the future, sign-in is refused. Null when not locked. */
    @Column(name = "locked_until")
    private LocalDateTime lockedUntil;

    /** When the password was last reset (UTC). Sign-in tokens issued before this stop working. */
    @Column(name = "password_changed_at")
    private LocalDateTime passwordChangedAt;

    /** Contact phone number, used to fill in checkout. Not the number M-Pesa charges. */
    @Column(name = "phone")
    private String phone;

    /** The profile photo, as uploads/avatars/<name>.png, or null to show the initials instead. */
    @Column(name = "avatar")
    private String avatar;

    /** "light", "dark" or "system" (follow the device). */
    @Column(name = "theme", nullable = false)
    private String theme = "system";

    /** Whether messages about orders may be sent by email, SMS and WhatsApp once those are connected. */
    @Column(name = "notify_email", nullable = false)
    private boolean notifyEmail = true;

    @Column(name = "notify_sms", nullable = false)
    private boolean notifySms = true;

    @Column(name = "notify_whatsapp", nullable = false)
    private boolean notifyWhatsapp = true;

    /** True once the user has opened the confirmation link sent to their email address. */
    @Column(name = "email_verified", nullable = false)
    private boolean emailVerified;

    /** True when sign-in also asks for a code from the user's authenticator app. */
    @Column(name = "mfa_enabled", nullable = false)
    private boolean mfaEnabled;

    /** The authenticator secret, encrypted. Null when two-step sign-in has never been set up. */
    @Column(name = "mfa_secret")
    private String mfaSecret;

    /** The time step of the last code accepted, so the same code cannot be used twice. */
    @Column(name = "mfa_last_step")
    private Long mfaLastStep;

    /** Set when the user signs out (UTC). Sign-in tokens issued before this stop working. */
    @Column(name = "sessions_valid_after")
    private LocalDateTime sessionsValidAfter;

    /** Stored in UTC. */
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    /** True while the account is temporarily locked after too many wrong passwords. */
    public boolean isLockedAt(LocalDateTime now) {
        return lockedUntil != null && lockedUntil.isAfter(now);
    }

    // ---- Getters and setters: plain read and write access to the fields above. ----

    public Long getId() { return id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public int getFailedLogins() { return failedLogins; }
    public void setFailedLogins(int failedLogins) { this.failedLogins = failedLogins; }

    public LocalDateTime getLockedUntil() { return lockedUntil; }
    public void setLockedUntil(LocalDateTime lockedUntil) { this.lockedUntil = lockedUntil; }

    public LocalDateTime getPasswordChangedAt() { return passwordChangedAt; }
    public void setPasswordChangedAt(LocalDateTime passwordChangedAt) { this.passwordChangedAt = passwordChangedAt; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getAvatar() { return avatar; }
    public void setAvatar(String avatar) { this.avatar = avatar; }

    public String getTheme() { return theme; }
    public void setTheme(String theme) { this.theme = theme; }

    public boolean isNotifyEmail() { return notifyEmail; }
    public void setNotifyEmail(boolean notifyEmail) { this.notifyEmail = notifyEmail; }

    public boolean isNotifySms() { return notifySms; }
    public void setNotifySms(boolean notifySms) { this.notifySms = notifySms; }

    public boolean isNotifyWhatsapp() { return notifyWhatsapp; }
    public void setNotifyWhatsapp(boolean notifyWhatsapp) { this.notifyWhatsapp = notifyWhatsapp; }

    public boolean isEmailVerified() { return emailVerified; }
    public void setEmailVerified(boolean emailVerified) { this.emailVerified = emailVerified; }

    public boolean isMfaEnabled() { return mfaEnabled; }
    public void setMfaEnabled(boolean mfaEnabled) { this.mfaEnabled = mfaEnabled; }

    public String getMfaSecret() { return mfaSecret; }
    public void setMfaSecret(String mfaSecret) { this.mfaSecret = mfaSecret; }

    public Long getMfaLastStep() { return mfaLastStep; }
    public void setMfaLastStep(Long mfaLastStep) { this.mfaLastStep = mfaLastStep; }

    public LocalDateTime getSessionsValidAfter() { return sessionsValidAfter; }
    public void setSessionsValidAfter(LocalDateTime sessionsValidAfter) { this.sessionsValidAfter = sessionsValidAfter; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}

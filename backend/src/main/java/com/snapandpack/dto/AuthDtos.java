package com.snapandpack.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/** Request and response bodies for signing in, registering and resetting a password. */
public final class AuthDtos {

    private AuthDtos() {
    }

    /** What the register form sends. */
    public record RegisterRequest(
            @NotBlank(message = "Enter your name") @Size(max = 100)
            @Pattern(regexp = Names.FULL_NAME, message = Names.FULL_NAME_MESSAGE) String name,
            @NotBlank(message = "Enter your email") @Email(message = "Enter a valid email address") @Size(max = 255) String email,
            @NotBlank(message = "Enter a password") String password) {
    }

    /** What the sign-in form sends. */
    public record LoginRequest(
            @NotBlank(message = "Enter your email") String email,
            @NotBlank(message = "Enter your password") String password,
            /** The authenticator or recovery code. Only needed for accounts with two-step sign-in. */
            @Size(max = 20) String code) {
    }

    /** What the "confirm your email" page sends: the code from the link. */
    public record VerifyEmailRequest(
            @NotBlank(message = "This confirmation link is not valid") @Size(max = 200) String token) {
    }


    /** What the "forgot password" form sends. */
    public record ForgotPasswordRequest(
            @NotBlank(message = "Enter your email") @Size(max = 255) String email) {
    }

    /** What the "choose a new password" form sends: the code from the link and the new password. */
    public record ResetPasswordRequest(
            @NotBlank(message = "This reset link is not valid") @Size(max = 200) String token,
            @NotBlank(message = "Enter a new password") String password) {
    }

    /** A reset link the admin can pass to a user, and when it stops working. */
    public record ResetLinkResponse(String link, Instant expiresAt) {
    }

    /** A plain message for the front end to show. */
    public record MessageResponse(String message) {
    }
}

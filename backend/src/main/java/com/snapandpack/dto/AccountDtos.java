package com.snapandpack.dto;

import com.snapandpack.model.DeliveryAddress;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Request and response bodies for the signed-in user's own Account page. */
public final class AccountDtos {

    /** A phone number: digits and spaces, optionally starting with +, 9 to 18 characters. */
    static final String PHONE = "^\\+?[0-9][0-9 ]{8,17}$";

    private AccountDtos() {
    }

    /** Name and contact phone. An empty phone removes it. */
    public record ProfileRequest(
            @NotBlank(message = "Enter your name") @Size(max = 100)
            @Pattern(regexp = Names.FULL_NAME, message = Names.FULL_NAME_MESSAGE) String name,
            @Size(max = 30) @Pattern(regexp = "^$|" + PHONE, message = "Enter a valid phone number, digits only") String phone) {
    }

    /** Changing the email address needs the current password. */
    public record EmailChangeRequest(
            @NotBlank(message = "Enter the new email") @Email(message = "Enter a valid email address") @Size(max = 255) String email,
            @NotBlank(message = "Enter your password") String password) {
    }

    /** Changing the password needs the current one. */
    public record PasswordChangeRequest(
            @NotBlank(message = "Enter your current password") String currentPassword,
            @NotBlank(message = "Enter a new password") String newPassword) {
    }

    /** Look of the site and which channels may carry messages about orders. */
    public record PreferencesRequest(
            @NotNull @Pattern(regexp = "light|dark|system", message = "Choose light, dark or system") String theme,
            boolean notifyEmail, boolean notifySms, boolean notifyWhatsapp) {
    }

    /** A delivery location to save or update. */
    public record AddressRequest(
            @NotBlank(message = "Give the location a name, for example Home") @Size(max = 50) String label,
            @NotBlank(message = "Enter the delivery address") @Size(max = 500) String address,
            boolean makeDefault) {
    }

    /** A saved delivery location as the front end sees it. */
    public record AddressResponse(Long id, String label, String address, boolean isDefault) {

        /** Copies a saved location from the database into a response. */
        public static AddressResponse from(DeliveryAddress a) {
            return new AddressResponse(a.getId(), a.getLabel(), a.getAddress(), a.isDefaultAddress());
        }
    }
}

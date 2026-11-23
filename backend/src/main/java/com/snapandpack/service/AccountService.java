package com.snapandpack.service;

import com.snapandpack.dto.AccountDtos.AddressRequest;
import com.snapandpack.dto.AccountDtos.AddressResponse;
import com.snapandpack.dto.AccountDtos.PreferencesRequest;
import com.snapandpack.dto.UserDtos.UserResponse;
import com.snapandpack.exception.ApiException;
import com.snapandpack.model.DeliveryAddress;
import com.snapandpack.model.User;
import com.snapandpack.repository.DeliveryAddressRepository;
import com.snapandpack.repository.UserRepository;
import com.snapandpack.security.PasswordPolicy;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * The signed-in user's own Account page: name, phone, profile photo, email, password,
 * saved delivery locations, theme and message preferences. Every method works on the
 * caller's own account only.
 */
@Service
public class AccountService {

    /** The most delivery locations one account can save. */
    static final int MAX_ADDRESSES = 10;

    private final UserRepository users;
    private final DeliveryAddressRepository addresses;
    private final PasswordEncoder passwordEncoder;
    private final UploadService uploads;
    private final EmailVerificationService emailVerification;
    private final NotificationService notifications;
    private final AuditService audit;

    /** Receives the services and database access this class needs. */
    public AccountService(UserRepository users, DeliveryAddressRepository addresses, PasswordEncoder passwordEncoder,
                          UploadService uploads, EmailVerificationService emailVerification,
                          NotificationService notifications, AuditService audit) {
        this.users = users;
        this.addresses = addresses;
        this.passwordEncoder = passwordEncoder;
        this.uploads = uploads;
        this.emailVerification = emailVerification;
        this.notifications = notifications;
        this.audit = audit;
    }

    /** Saves the user's name and contact phone. An empty phone removes it. */
    @Transactional
    public UserResponse updateProfile(Long userId, String name, String phone) {
        User user = find(userId);
        user.setName(name.trim().replaceAll("\\s+", " "));
        user.setPhone(phone == null || phone.isBlank() ? null : phone.trim());
        return UserResponse.from(user);
    }

    /**
     * Changes the email address after checking the password. The new address has to be confirmed
     * with a link, like a new account's. A notice goes to the old address first, so the owner hears
     * about it if someone else made the change.
     */
    @Transactional
    public UserResponse changeEmail(Long userId, String newEmail, String password, String siteUrl) {
        User user = find(userId);
        requirePassword(user, password);
        String clean = newEmail.trim().toLowerCase();
        if (clean.equals(user.getEmail())) {
            throw ApiException.badRequest("That is already your email address.");
        }
        if (users.existsByEmailIgnoreCase(clean)) {
            throw ApiException.conflict("That email is already registered");
        }
        notifications.notify(user, "Your email address was changed",
                "The email on your account was changed to " + clean + ". If you did not do this, reset your password straight away.",
                "pages/account.html");
        String old = user.getEmail();
        user.setEmail(clean);
        user.setEmailVerified(false);
        emailVerification.send(user, siteUrl);
        audit.record(user, "EMAIL_CHANGED", old + " to " + clean);
        return UserResponse.from(user);
    }

    /**
     * Changes the password after checking the current one. Every other sign-in of this account ends;
     * the caller is given a fresh sign-in by the controller.
     */
    @Transactional
    public User changePassword(Long userId, String currentPassword, String newPassword) {
        User user = find(userId);
        requirePassword(user, currentPassword);
        PasswordPolicy.check(newPassword);
        if (passwordEncoder.matches(newPassword, user.getPasswordHash())) {
            throw ApiException.badRequest("The new password must be different from the current one.");
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setPasswordChangedAt(LocalDateTime.now(ZoneOffset.UTC));
        audit.record(user, "PASSWORD_CHANGED", "Password changed from the Account page");
        notifications.notify(user, "Your password was changed",
                "The password on your account was changed. If you did not do this, reset it straight away.", "pages/account.html");
        return user;
    }

    /** Saves the theme and which outside channels may carry messages about orders. */
    @Transactional
    public UserResponse updatePreferences(Long userId, PreferencesRequest request) {
        User user = find(userId);
        user.setTheme(request.theme());
        user.setNotifyEmail(request.notifyEmail());
        user.setNotifySms(request.notifySms());
        user.setNotifyWhatsapp(request.notifyWhatsapp());
        return UserResponse.from(user);
    }

    /** Replaces the profile photo with an uploaded one, and deletes the old file. */
    @Transactional
    public UserResponse setAvatar(Long userId, MultipartFile file) {
        User user = find(userId);
        String path = uploads.saveAvatar(file);
        uploads.deleteAvatar(user.getAvatar());
        user.setAvatar(path);
        return UserResponse.from(user);
    }

    /** Removes the profile photo, so the initials are shown instead. */
    @Transactional
    public UserResponse removeAvatar(Long userId) {
        User user = find(userId);
        uploads.deleteAvatar(user.getAvatar());
        user.setAvatar(null);
        return UserResponse.from(user);
    }

    /** The user's saved delivery locations, the default one first. */
    @Transactional(readOnly = true)
    public List<AddressResponse> addresses(Long userId) {
        return addresses.findByUserIdOrderByDefaultAddressDescIdAsc(userId).stream().map(AddressResponse::from).toList();
    }

    /** Saves a new delivery location. The first one saved becomes the default. */
    @Transactional
    public AddressResponse addAddress(Long userId, AddressRequest request) {
        long count = addresses.countByUserId(userId);
        if (count >= MAX_ADDRESSES) {
            throw ApiException.badRequest("You can save up to " + MAX_ADDRESSES + " delivery locations. Delete one first.");
        }
        DeliveryAddress address = new DeliveryAddress();
        address.setUserId(userId);
        address.setCreatedAt(LocalDateTime.now(ZoneOffset.UTC));
        apply(address, request, request.makeDefault() || count == 0);
        return AddressResponse.from(addresses.save(address));
    }

    /** Changes a saved delivery location. Fails with "not found" for someone else's. */
    @Transactional
    public AddressResponse updateAddress(Long userId, Long addressId, AddressRequest request) {
        DeliveryAddress address = findAddress(userId, addressId);
        apply(address, request, request.makeDefault() || address.isDefaultAddress());
        return AddressResponse.from(address);
    }

    /** Deletes a saved delivery location. If it was the default, the oldest remaining one becomes the default. */
    @Transactional
    public void deleteAddress(Long userId, Long addressId) {
        DeliveryAddress address = findAddress(userId, addressId);
        boolean wasDefault = address.isDefaultAddress();
        addresses.delete(address);
        addresses.flush();
        if (wasDefault) {
            addresses.findByUserIdOrderByDefaultAddressDescIdAsc(userId).stream().findFirst()
                    .ifPresent(next -> next.setDefaultAddress(true));
        }
    }

    /** Copies the form onto a location, and moves the default mark to it when asked. */
    private void apply(DeliveryAddress address, AddressRequest request, boolean makeDefault) {
        if (makeDefault && !address.isDefaultAddress()) {
            addresses.clearDefault(address.getUserId());
        }
        address.setLabel(request.label().trim());
        address.setAddress(request.address().trim());
        address.setDefaultAddress(makeDefault);
    }

    /** Loads one of the user's own locations, or fails with "not found". */
    private DeliveryAddress findAddress(Long userId, Long addressId) {
        return addresses.findByIdAndUserId(addressId, userId)
                .orElseThrow(() -> ApiException.notFound("Delivery location not found"));
    }

    /** Fails unless the password is the user's own. */
    private void requirePassword(User user, String password) {
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw ApiException.badRequest("That password is not right.");
        }
    }

    /** Loads an account or fails with "not found". */
    private User find(Long id) {
        return users.findById(id).orElseThrow(() -> ApiException.notFound("Account not found"));
    }
}

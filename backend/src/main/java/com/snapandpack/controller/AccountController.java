package com.snapandpack.controller;

import com.snapandpack.dto.AccountDtos.AddressRequest;
import com.snapandpack.dto.AccountDtos.AddressResponse;
import com.snapandpack.dto.AccountDtos.EmailChangeRequest;
import com.snapandpack.dto.AccountDtos.PasswordChangeRequest;
import com.snapandpack.dto.AccountDtos.PreferencesRequest;
import com.snapandpack.dto.AccountDtos.ProfileRequest;
import com.snapandpack.dto.UserDtos.UserResponse;
import com.snapandpack.model.User;
import com.snapandpack.security.CurrentUser;
import com.snapandpack.security.SessionCookie;
import com.snapandpack.security.TokenService;
import com.snapandpack.service.AccountService;
import com.snapandpack.web.SiteUrl;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Addresses for the signed-in user's own account settings (/api/account/...). Any signed-in user. */
@RestController
@RequestMapping("/api/account")
public class AccountController {

    private final AccountService accountService;
    private final TokenService tokens;
    private final SessionCookie sessionCookie;
    private final SiteUrl siteUrl;

    /** Receives the services this controller passes requests to. */
    public AccountController(AccountService accountService, TokenService tokens, SessionCookie sessionCookie, SiteUrl siteUrl) {
        this.accountService = accountService;
        this.tokens = tokens;
        this.sessionCookie = sessionCookie;
        this.siteUrl = siteUrl;
    }

    /** PUT /api/account/profile: saves name and contact phone. */
    @PutMapping("/profile")
    public UserResponse updateProfile(Authentication authentication, @Valid @RequestBody ProfileRequest request) {
        return accountService.updateProfile(CurrentUser.id(authentication), request.name(), request.phone());
    }

    /** POST /api/account/email: changes the email address (needs the password); the new one must be confirmed. */
    @PostMapping("/email")
    public UserResponse changeEmail(Authentication authentication, @Valid @RequestBody EmailChangeRequest request) {
        return accountService.changeEmail(CurrentUser.id(authentication), request.email(), request.password(), siteUrl.current());
    }

    /**
     * POST /api/account/password: changes the password (needs the current one). Other sign-ins end;
     * this browser gets a fresh sign-in cookie so it stays signed in.
     */
    @PostMapping("/password")
    public UserResponse changePassword(Authentication authentication, @Valid @RequestBody PasswordChangeRequest request,
                                       HttpServletRequest http, HttpServletResponse response) {
        User user = accountService.changePassword(CurrentUser.id(authentication), request.currentPassword(), request.newPassword());
        sessionCookie.write(http, response, tokens.issue(user));
        return UserResponse.from(user);
    }

    /** PUT /api/account/preferences: saves the theme and message preferences. */
    @PutMapping("/preferences")
    public UserResponse updatePreferences(Authentication authentication, @Valid @RequestBody PreferencesRequest request) {
        return accountService.updatePreferences(CurrentUser.id(authentication), request);
    }

    /** POST /api/account/avatar: uploads a profile photo (JPEG or PNG, up to 2 MB). */
    @PostMapping("/avatar")
    public UserResponse uploadAvatar(Authentication authentication, @RequestParam("file") MultipartFile file) {
        return accountService.setAvatar(CurrentUser.id(authentication), file);
    }

    /** DELETE /api/account/avatar: removes the profile photo; the initials are shown instead. */
    @DeleteMapping("/avatar")
    public UserResponse removeAvatar(Authentication authentication) {
        return accountService.removeAvatar(CurrentUser.id(authentication));
    }

    /** GET /api/account/addresses: the saved delivery locations. */
    @GetMapping("/addresses")
    public List<AddressResponse> addresses(Authentication authentication) {
        return accountService.addresses(CurrentUser.id(authentication));
    }

    /** POST /api/account/addresses: saves a new delivery location. */
    @PostMapping("/addresses")
    @ResponseStatus(HttpStatus.CREATED)
    public AddressResponse addAddress(Authentication authentication, @Valid @RequestBody AddressRequest request) {
        return accountService.addAddress(CurrentUser.id(authentication), request);
    }

    /** PUT /api/account/addresses/{id}: changes a saved delivery location. */
    @PutMapping("/addresses/{id}")
    public AddressResponse updateAddress(Authentication authentication, @PathVariable Long id,
                                         @Valid @RequestBody AddressRequest request) {
        return accountService.updateAddress(CurrentUser.id(authentication), id, request);
    }

    /** DELETE /api/account/addresses/{id}: deletes a saved delivery location. */
    @DeleteMapping("/addresses/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAddress(Authentication authentication, @PathVariable Long id) {
        accountService.deleteAddress(CurrentUser.id(authentication), id);
    }
}

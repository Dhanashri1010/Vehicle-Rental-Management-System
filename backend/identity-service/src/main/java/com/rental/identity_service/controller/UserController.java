package com.rental.identity_service.controller;

import com.rental.identity_service.dto.*;
import com.rental.identity_service.security.CustomUserDetails;
import com.rental.identity_service.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users/me")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public UserResponse getProfile(@AuthenticationPrincipal CustomUserDetails principal) {
        return userService.getProfile(principal.getUser().getId());
    }

    @PutMapping
    public UserResponse updateProfile(@AuthenticationPrincipal CustomUserDetails principal,
                                      @Valid @RequestBody UpdateProfileRequest request) {
        return userService.updateProfile(principal.getUser().getId(), request);
    }

    @PutMapping("/password")
    public MessageResponse changePassword(@AuthenticationPrincipal CustomUserDetails principal,
                                          @Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(principal.getUser().getId(), request);
        return new MessageResponse("Password changed successfully");
    }

    @PostMapping("/roles")
    public UserResponse addRole(@AuthenticationPrincipal CustomUserDetails principal,
                                @Valid @RequestBody RoleRequest request) {
        return userService.addRole(principal.getUser().getId(), request.getRole());
    }

    @DeleteMapping("/roles/{role}")
    public UserResponse removeRole(@AuthenticationPrincipal CustomUserDetails principal,
                                   @PathVariable String role) {
        return userService.removeRole(principal.getUser().getId(), role);
    }

    @PostMapping("/refresh-token")
    public AuthResponse refreshToken(@AuthenticationPrincipal CustomUserDetails principal) {
        return userService.issueFreshToken(principal.getUser().getId());
    }
}
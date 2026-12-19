package com.rental.identity_service.controller;
import com.rental.identity_service.dto.*;
import com.rental.identity_service.service.AuthService;
import com.rental.identity_service.service.OtpService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final OtpService otpService;

    public AuthController(AuthService authService, OtpService otpService) {
        this.authService = authService;
        this.otpService = otpService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/otp/send")
    public MessageResponse sendVerificationOtp(@Valid @RequestBody OtpSendRequest request) {
        return new MessageResponse(otpService.sendVerificationOtp(request.getIdentifier()));
    }

    @PostMapping("/otp/verify")
    public MessageResponse verifyOtp(@Valid @RequestBody OtpVerifyRequest request) {
        otpService.verifyVerificationOtp(request.getIdentifier(), request.getOtp());
        return new MessageResponse("Verified successfully");
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/login/otp/send")
    public MessageResponse sendLoginOtp(@Valid @RequestBody OtpSendRequest request) {
        return new MessageResponse(otpService.sendLoginOtp(request.getIdentifier()));
    }

    @PostMapping("/login/otp")
    public AuthResponse loginWithOtp(@Valid @RequestBody OtpLoginRequest request) {
        return authService.loginWithOtp(request);
    }

    @PostMapping("/forgot-password/otp/send")
    public MessageResponse sendPasswordResetOtp(
            @Valid @RequestBody OtpSendRequest request) {

        return new MessageResponse(
                otpService.sendPasswordResetOtp(request.getIdentifier())
        );
    }

    @PostMapping("/forgot-password/reset")
    public MessageResponse resetPassword(
            @Valid @RequestBody PasswordResetRequest request) {

        otpService.resetPassword(
                request.getEmail(),
                request.getOtp(),
                request.getNewPassword()
        );

        return new MessageResponse("Password reset successfully");
    }

}
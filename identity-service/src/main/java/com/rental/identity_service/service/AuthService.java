package com.rental.identity_service.service;
import com.rental.identity_service.dto.*;
import com.rental.identity_service.entity.AccountStatus;
import com.rental.identity_service.entity.Role;
import com.rental.identity_service.entity.User;
import com.rental.identity_service.exception.AccountNotActiveException;
import com.rental.identity_service.exception.DuplicateResourceException;
import com.rental.identity_service.exception.ResourceNotFoundException;
import com.rental.identity_service.repository.RoleRepository;
import com.rental.identity_service.repository.UserRepository;
import com.rental.identity_service.security.CustomUserDetails;
import com.rental.identity_service.security.JwtService;
import com.rental.identity_service.exception.InvalidRequestException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Set;

@Service
public class AuthService {

    private static final String RENTER = "RENTER";
    private static final String ADMIN = "ADMIN";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final OtpService otpService;

    public AuthService(UserRepository userRepository,
                       RoleRepository roleRepository,
                       PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager,
                       JwtService jwtService,
                       OtpService otpService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.otpService = otpService;
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        String mobile = request.getMobile().trim();

        if (userRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("Email is already registered");
        }
        if (userRepository.existsByMobile(mobile)) {
            throw new DuplicateResourceException("Mobile number is already registered");
        }

        Set<String> roleNames = (request.getRoles() == null || request.getRoles().isEmpty())
                ? Set.of(RENTER)
                : request.getRoles();

        Set<Role> roles = new HashSet<>();
        for (String name : roleNames) {
            if (ADMIN.equals(name)) {
                throw new InvalidRequestException("The ADMIN role cannot be assigned");
            }
            roles.add(roleRepository.findByName(name)
                    .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + name)));
        }

        User user = new User();
        user.setFullName(request.getFullName().trim());
        user.setEmail(email);
        user.setMobile(mobile);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setRoles(roles);
        userRepository.save(user);

        otpService.sendVerificationOtps(user);

        return UserResponse.from(user);
    }

    /** Login method 1: email or mobile + password, checked by DaoAuthenticationProvider. */
    public AuthResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getIdentifier().trim(), request.getPassword()));


        User user = ((CustomUserDetails) authentication.getPrincipal()).getUser();
        return createAuthResponse(user);
    }

    /** Login method 2: email or mobile + OTP. */
    public AuthResponse loginWithOtp(OtpLoginRequest request) {
        User user = otpService.verifyLoginOtp(request.getIdentifier(), request.getOtp());
        return createAuthResponse(user);
    }

    private AuthResponse createAuthResponse(User user) {
        checkAccountStatus(user);

        return new AuthResponse(
                jwtService.generateToken(user),
                "Bearer",
                jwtService.getExpirationSeconds(),
                UserResponse.from(user));
    }

    private void checkAccountStatus(User user) {
        AccountStatus status = user.getAccountStatus();

        if (status == AccountStatus.PENDING_VERIFICATION) {
            throw new AccountNotActiveException("Verify your email and mobile number before logging in");
        }
        if (status == AccountStatus.SUSPENDED) {
            throw new AccountNotActiveException("Your account is suspended. Please contact support.");
        }
        if (status == AccountStatus.BLOCKED) {
            throw new AccountNotActiveException("Your account is blocked. Please contact support.");
        }
    }
}
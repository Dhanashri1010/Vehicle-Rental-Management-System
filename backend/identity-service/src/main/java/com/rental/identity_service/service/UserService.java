package com.rental.identity_service.service;

import com.rental.identity_service.dto.AuthResponse;
import com.rental.identity_service.dto.ChangePasswordRequest;
import com.rental.identity_service.dto.PublicHostResponse;
import com.rental.identity_service.dto.UpdateProfileRequest;
import com.rental.identity_service.dto.UserResponse;
import com.rental.identity_service.entity.AccountStatus;
import com.rental.identity_service.entity.Role;
import com.rental.identity_service.entity.User;
import com.rental.identity_service.exception.InvalidRequestException;
import com.rental.identity_service.exception.ResourceNotFoundException;
import com.rental.identity_service.repository.RoleRepository;
import com.rental.identity_service.repository.UserRepository;
import com.rental.identity_service.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class UserService {

    private static final String ADMIN = "ADMIN";
    private static final Set<String> SELF_ASSIGNABLE_ROLES = Set.of("RENTER", "OWNER");

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public UserService(UserRepository userRepository,
                       RoleRepository roleRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional(readOnly = true)
    public AuthResponse issueFreshToken(Long userId) {
        User user = findUser(userId);
        return new AuthResponse(
                jwtService.generateToken(user),
                "Bearer",
                jwtService.getExpirationSeconds(),
                UserResponse.from(user)
        );
    }

    public UserResponse getProfile(Long userId) {
        return UserResponse.from(findUser(userId));
    }

    @Transactional(readOnly = true)
    public PublicHostResponse getPublicHostProfile(Long hostUserId) {
        User user = findUser(hostUserId);
        boolean isOwner = user.getRoles().stream().anyMatch(role -> "OWNER".equals(role.getName()));
        if (!isOwner) {
            throw new ResourceNotFoundException("Host not found");
        }
        return PublicHostResponse.from(user);
    }

    @Transactional
    public UserResponse updateProfile(Long userId, UpdateProfileRequest request) {
        User user = findUser(userId);
        user.setFullName(request.getFullName().trim());
        return UserResponse.from(userRepository.save(user));
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        User user = findUser(userId);

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPasswordHash())) {
            throw new InvalidRequestException("Current password is incorrect");
        }
        if (passwordEncoder.matches(request.getNewPassword(), user.getPasswordHash())) {
            throw new InvalidRequestException("New password must be different from the current password");
        }

        // Update the password
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));

// Invalidate all previously generated JWT tokens
        user.setTokenVersion(user.getTokenVersion() + 1);

        userRepository.save(user);
    }

    @Transactional
    public UserResponse addRole(Long userId, String roleName) {
        checkSelfAssignable(roleName);

        User user = findUser(userId);
        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + roleName));

        user.getRoles().add(role);
        return UserResponse.from(userRepository.save(user));
    }

    @Transactional
    public UserResponse removeRole(Long userId, String roleName) {
        checkSelfAssignable(roleName);

        User user = findUser(userId);
        boolean hasRole = user.getRoles().stream().anyMatch(role -> role.getName().equals(roleName));

        if (!hasRole) {
            throw new InvalidRequestException("You do not have the " + roleName + " role");
        }
        if (user.getRoles().size() == 1) {
            throw new InvalidRequestException("At least one role is required");
        }

        user.getRoles().removeIf(role -> role.getName().equals(roleName));
        return UserResponse.from(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public List<UserResponse> listUsers(String roleName) {
        List<User> users = (roleName != null && !roleName.isBlank())
                ? userRepository.findByRoles_NameOrderByIdDesc(roleName.trim().toUpperCase(Locale.ROOT))
                : userRepository.findAllByOrderByIdDesc();
        return users.stream().map(UserResponse::from).toList();
    }

    /** Used by the ADMIN endpoint only. */
    @Transactional
    public UserResponse updateAccountStatus(Long userId, AccountStatus newStatus) {
        if (newStatus == AccountStatus.PENDING_VERIFICATION) {
            throw new InvalidRequestException("Account status cannot be set to PENDING_VERIFICATION");
        }

        User user = findUser(userId);

        boolean isAdmin = user.getRoles().stream().anyMatch(role -> ADMIN.equals(role.getName()));
        if (isAdmin) {
            throw new InvalidRequestException("The status of an admin account cannot be changed");
        }
        if (newStatus == AccountStatus.ACTIVE && !(user.isEmailVerified() && user.isMobileVerified())) {
            throw new InvalidRequestException("Email and mobile number must be verified before the account can be activated");
        }

        // Invalidate existing JWT tokens when account status changes
        if (user.getAccountStatus() != newStatus) {
            user.setTokenVersion(user.getTokenVersion() + 1);
        }

        user.setAccountStatus(newStatus);

        return UserResponse.from(userRepository.save(user));
    }

    private void checkSelfAssignable(String roleName) {
        if (ADMIN.equals(roleName)) {
            throw new InvalidRequestException("The ADMIN role cannot be assigned or removed");
        }
        if (!SELF_ASSIGNABLE_ROLES.contains(roleName)) {
            throw new InvalidRequestException("Role must be RENTER or OWNER");
        }
    }

    private User findUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
}
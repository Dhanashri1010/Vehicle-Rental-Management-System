package com.rental.identity_service.config;
import com.rental.identity_service.dto.UserResponse;
import com.rental.identity_service.entity.AccountStatus;
import com.rental.identity_service.entity.Role;
import com.rental.identity_service.entity.User;
import com.rental.identity_service.repository.RoleRepository;
import com.rental.identity_service.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

@Component
public class DataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private static final List<String> ROLE_NAMES = List.of("RENTER", "OWNER", "ADMIN");
    private static final String ADMIN = "ADMIN";

    private static final Pattern NAME_PATTERN = Pattern.compile("^[A-Za-z ]{2,100}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern MOBILE_PATTERN = Pattern.compile("^[6-9]\\d{9}$");
    private static final Pattern PASSWORD_PATTERN =
            Pattern.compile("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9])[\\x21-\\x7E]{8,72}$");

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    private final String adminFullName;
    private final String adminEmail;
    private final String adminMobile;
    private final String adminPassword;

    public DataInitializer(RoleRepository roleRepository,
                           UserRepository userRepository,
                           PasswordEncoder passwordEncoder,
                           @Value("${app.admin.full-name:}") String adminFullName,
                           @Value("${app.admin.email:}") String adminEmail,
                           @Value("${app.admin.mobile:}") String adminMobile,
                           @Value("${app.admin.password:}") String adminPassword) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminFullName = adminFullName;
        this.adminEmail = adminEmail;
        this.adminMobile = adminMobile;
        this.adminPassword = adminPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        createMissingRoles();
        createFirstAdmin();
    }

    private void createMissingRoles() {
        for (String name : ROLE_NAMES) {
            if (!roleRepository.existsByName(name)) {
                roleRepository.save(new Role(name));
                log.info("Role created: {}", name);
            }
        }
    }

    private void createFirstAdmin() {
        if (userRepository.existsByRoles_Name(ADMIN)) {
            return;
        }

        if (isBlank(adminFullName) || isBlank(adminEmail) || isBlank(adminMobile) || isBlank(adminPassword)) {
            log.warn("No ADMIN account exists. Set ADMIN_FULL_NAME, ADMIN_EMAIL, ADMIN_MOBILE and ADMIN_PASSWORD and restart.");
            return;
        }

        String fullName = adminFullName.trim();
        String email = adminEmail.trim().toLowerCase();
        String mobile = adminMobile.trim();

        if (!NAME_PATTERN.matcher(fullName).matches()) {
            throw new IllegalStateException("ADMIN_FULL_NAME must contain only letters and spaces (2 to 100 characters)");
        }
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            throw new IllegalStateException("ADMIN_EMAIL is not a valid email address");
        }
        if (!MOBILE_PATTERN.matcher(mobile).matches()) {
            throw new IllegalStateException("ADMIN_MOBILE must be a valid 10-digit Indian mobile number");
        }
        if (!PASSWORD_PATTERN.matcher(adminPassword).matches()) {
            throw new IllegalStateException("ADMIN_PASSWORD does not meet the password rules");
        }
        if (userRepository.existsByEmail(email) || userRepository.existsByMobile(mobile)) {
            throw new IllegalStateException("ADMIN_EMAIL or ADMIN_MOBILE already belongs to another account");
        }

        Role adminRole = roleRepository.findByName(ADMIN)
                .orElseThrow(() -> new IllegalStateException("ADMIN role is missing"));

        Set<Role> roles = new HashSet<>();
        roles.add(adminRole);

        User admin = new User();
        admin.setFullName(fullName);
        admin.setEmail(email);
        admin.setMobile(mobile);
        admin.setPasswordHash(passwordEncoder.encode(adminPassword));
        admin.setRoles(roles);
        admin.setEmailVerified(true);
        admin.setMobileVerified(true);
        admin.setAccountStatus(AccountStatus.ACTIVE);
        userRepository.save(admin);

        log.info("First ADMIN account created for {}. Remove the ADMIN_* environment variables now.",
                UserResponse.maskEmail(email));
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
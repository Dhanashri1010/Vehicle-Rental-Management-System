package com.rental.identity_service;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.rental.identity_service.entity.Otp;
import com.rental.identity_service.entity.OtpType;
import com.rental.identity_service.entity.Role;
import com.rental.identity_service.entity.User;
import com.rental.identity_service.repository.OtpRepository;
import com.rental.identity_service.repository.RoleRepository;
import com.rental.identity_service.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class IdentityApiTest {

    private static final String PASSWORD = "Renter@123";
    private static final String KNOWN_OTP = "123456";
    private static final String WRONG_OTP = "000000";
    private static final String ADMIN_EMAIL = "admin.test@example.com";
    private static final String ADMIN_PASSWORD = "Admin@Test123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private OtpRepository otpRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private record TestUser(String email, String mobile) {
    }

    // ================================================================ roles and admin setup

    @Test
    void threeRolesExistAndOnlyOneAdminIsCreatedFromEnvironmentSettings() {
        Set<String> roleNames = roleRepository.findAll().stream().map(Role::getName).collect(Collectors.toSet());
        assertEquals(Set.of("RENTER", "OWNER", "ADMIN"), roleNames);

        User admin = userRepository.findByEmail(ADMIN_EMAIL).orElseThrow();
        assertEquals(1, admin.getRoles().size());
        assertEquals("ADMIN", admin.getRoles().iterator().next().getName());
        assertTrue(admin.isEmailVerified() && admin.isMobileVerified());
        assertTrue(passwordEncoder.matches(ADMIN_PASSWORD, admin.getPasswordHash()));
    }

    // ================================================================ registration

    @Test
    void registerCreatesPendingRenterWithMaskedResponse() throws Exception {
        String email = newEmail();
        String mobile = newMobile();

        register(email, mobile, PASSWORD, null)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(email.charAt(0) + "*****" + email.substring(email.indexOf('@'))))
                .andExpect(jsonPath("$.mobile").value("******" + mobile.substring(6)))
                .andExpect(jsonPath("$.roles.length()").value(1))
                .andExpect(jsonPath("$.roles[0]").value("RENTER"))
                .andExpect(jsonPath("$.accountStatus").value("PENDING_VERIFICATION"))
                .andExpect(jsonPath("$.emailVerified").value(false))
                .andExpect(jsonPath("$.mobileVerified").value(false))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void registerAllowsRenterAndOwnerTogether() throws Exception {
        register(newEmail(), newMobile(), PASSWORD, List.of("RENTER", "OWNER"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.roles.length()").value(2));
    }

    @Test
    void registerRejectsAdminRole() throws Exception {
        register(newEmail(), newMobile(), PASSWORD, List.of("ADMIN")).andExpect(status().isBadRequest());
        register(newEmail(), newMobile(), PASSWORD, List.of("RENTER", "ADMIN")).andExpect(status().isBadRequest());
    }

    @Test
    void registerValidatesNameEmailMobileAndPassword() throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("fullName", "Ravi123");
        body.put("email", "not-an-email");
        body.put("mobile", "12345");
        body.put("password", "weak");

        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(json(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.fullName").exists())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.mobile").exists())
                .andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    void registerRejectsEachMissingPasswordRule() throws Exception {
        for (String password : List.of("renter@123", "RENTER@123", "Renter@abc", "Renter1234", "Ren@1")) {
            register(newEmail(), newMobile(), password, null)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors.password").exists());
        }
    }

    @Test
    void registerRejectsDuplicateEmailAndMobile() throws Exception {
        String email = newEmail();
        String mobile = newMobile();
        register(email, mobile, PASSWORD, null).andExpect(status().isCreated());

        register(email, newMobile(), PASSWORD, null).andExpect(status().isConflict());
        register(newEmail(), mobile, PASSWORD, null).andExpect(status().isConflict());
    }

    @Test
    void passwordIsStoredAsBcryptHash() throws Exception {
        String email = newEmail();
        register(email, newMobile(), PASSWORD, null).andExpect(status().isCreated());

        String hash = userRepository.findByEmail(email).orElseThrow().getPasswordHash();
        assertNotEquals(PASSWORD, hash);
        assertTrue(hash.startsWith("$2"));
        assertTrue(passwordEncoder.matches(PASSWORD, hash));
    }

    // ================================================================ OTP verification

    @Test
    void registrationCreatesSeparateHashedOtpsWithFiveMinuteExpiry() throws Exception {
        String email = newEmail();
        register(email, newMobile(), PASSWORD, null).andExpect(status().isCreated());

        User user = userRepository.findByEmail(email).orElseThrow();
        Otp emailOtp = otpRepository.findByUserAndOtpType(user, OtpType.EMAIL_VERIFICATION).orElseThrow();
        Otp mobileOtp = otpRepository.findByUserAndOtpType(user, OtpType.MOBILE_VERIFICATION).orElseThrow();

        assertNotEquals(emailOtp.getId(), mobileOtp.getId());
        assertTrue(emailOtp.getOtpHash().startsWith("$2"));
        assertTrue(mobileOtp.getOtpHash().startsWith("$2"));
        assertTrue(emailOtp.getExpiresAt().isAfter(LocalDateTime.now().plusMinutes(4)));
        assertTrue(emailOtp.getExpiresAt().isBefore(LocalDateTime.now().plusMinutes(6)));
    }

    @Test
    void accountBecomesActiveOnlyAfterBothEmailAndMobileAreVerified() throws Exception {
        String email = newEmail();
        String mobile = newMobile();
        register(email, mobile, PASSWORD, null).andExpect(status().isCreated());

        login(email, PASSWORD).andExpect(status().isForbidden());

        verifyOtp(email, OtpType.EMAIL_VERIFICATION);
        assertEquals("PENDING_VERIFICATION",
                userRepository.findByEmail(email).orElseThrow().getAccountStatus().name());
        login(email, PASSWORD).andExpect(status().isForbidden());

        verifyOtp(mobile, OtpType.MOBILE_VERIFICATION);
        assertEquals("ACTIVE", userRepository.findByEmail(email).orElseThrow().getAccountStatus().name());
        login(email, PASSWORD).andExpect(status().isOk());
    }

    @Test
    void wrongOtpIsRejectedAndOtpCanOnlyBeUsedOnce() throws Exception {
        String email = newEmail();
        register(email, newMobile(), PASSWORD, null).andExpect(status().isCreated());
        setKnownOtp(email, OtpType.EMAIL_VERIFICATION);

        verifyRequest(email, WRONG_OTP).andExpect(status().isBadRequest());
        verifyRequest(email, KNOWN_OTP).andExpect(status().isOk());
        verifyRequest(email, KNOWN_OTP).andExpect(status().isBadRequest());
    }

    @Test
    void otpFormatIsValidated() throws Exception {
        verifyRequest("someone@example.com", "12ab56").andExpect(status().isBadRequest());
        verifyRequest("someone@example.com", "123").andExpect(status().isBadRequest());
    }

    @Test
    void otpIsLockedAfterFiveWrongAttempts() throws Exception {
        String email = newEmail();
        register(email, newMobile(), PASSWORD, null).andExpect(status().isCreated());
        setKnownOtp(email, OtpType.EMAIL_VERIFICATION);

        for (int attempt = 1; attempt <= 4; attempt++) {
            verifyRequest(email, WRONG_OTP).andExpect(status().isBadRequest());
        }
        verifyRequest(email, WRONG_OTP).andExpect(status().is(423));

        // even the correct code is refused once the OTP is locked
        verifyRequest(email, KNOWN_OTP).andExpect(status().is(423));
    }

    @Test
    void otpResendIsLimitedToThreeResends() throws Exception {
        String email = newEmail();
        register(email, newMobile(), PASSWORD, null).andExpect(status().isCreated());

        for (int resend = 1; resend <= 3; resend++) {
            sendOtpRequest("/api/auth/otp/send", email).andExpect(status().isOk());
        }
        sendOtpRequest("/api/auth/otp/send", email).andExpect(status().is(429));
    }

    @Test
    void otpSendMasksTheDestinationAndDoesNotRevealWhetherAnAccountExists() throws Exception {
        String email = newEmail();
        String mobile = newMobile();
        register(email, mobile, PASSWORD, null).andExpect(status().isCreated());

        sendOtpRequest("/api/auth/otp/send", email)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value(containsString("*****")))
                .andExpect(jsonPath("$.message").value(not(containsString(email))))
                .andExpect(jsonPath("$.otp").doesNotExist());

        sendOtpRequest("/api/auth/otp/send", mobile)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value(containsString("******" + mobile.substring(6))))
                .andExpect(jsonPath("$.message").value(not(containsString(mobile))));

        // an unknown email gets the same kind of reply
        sendOtpRequest("/api/auth/otp/send", newEmail())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value(containsString("*****")));
    }

    // ================================================================ login

    @Test
    void passwordLoginWorksWithEmailAndWithMobile() throws Exception {
        TestUser user = registerActiveUser();

        login(user.email(), PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresInSeconds").value(3600))
                .andExpect(jsonPath("$.user.email").value(not(containsString(user.email()))))
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist());

        login(user.mobile(), PASSWORD).andExpect(status().isOk());
    }

    @Test
    void wrongPasswordAndUnknownUserGetTheSameUnauthorizedResponse() throws Exception {
        TestUser user = registerActiveUser();

        login(user.email(), "Wrong@1234")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email/mobile or password"));
        login(newEmail(), PASSWORD)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email/mobile or password"));
    }

    @Test
    void otpLoginIssuesTokenAndOtpIsOneTime() throws Exception {
        TestUser user = registerActiveUser();

        sendOtpRequest("/api/auth/login/otp/send", user.email())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value(containsString("*****")));
        setKnownOtp(user.email(), OtpType.LOGIN);

        otpLoginRequest(user.email(), WRONG_OTP).andExpect(status().isBadRequest());

        String body = otpLoginRequest(user.email(), KNOWN_OTP)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists())
                .andReturn().getResponse().getContentAsString();
        String token = objectMapper.readTree(body).get("token").asText();

        mockMvc.perform(get("/api/users/me").header("Authorization", bearer(token))).andExpect(status().isOk());
        otpLoginRequest(user.email(), KNOWN_OTP).andExpect(status().isBadRequest());
    }

    @Test
    void verificationOtpCannotBeUsedToLogIn() throws Exception {
        String email = newEmail();
        register(email, newMobile(), PASSWORD, null).andExpect(status().isCreated());
        setKnownOtp(email, OtpType.EMAIL_VERIFICATION);

        otpLoginRequest(email, KNOWN_OTP).andExpect(status().isBadRequest());
    }

    @Test
    void otpLoginIsRefusedForAccountsThatAreNotActive() throws Exception {
        String email = newEmail();
        register(email, newMobile(), PASSWORD, null).andExpect(status().isCreated());

        sendOtpRequest("/api/auth/login/otp/send", email).andExpect(status().isOk());
        setKnownOtp(email, OtpType.LOGIN);

        otpLoginRequest(email, KNOWN_OTP).andExpect(status().isForbidden());
    }

    // ================================================================ JWT and security

    @Test
    void protectedEndpointsRejectMissingInvalidAndTamperedTokens() throws Exception {
        mockMvc.perform(get("/api/users/me")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/users/me").header("Authorization", "Bearer invalid.token.value"))
                .andExpect(status().isUnauthorized());

        TestUser user = registerActiveUser();
        String token = loginToken(user.email(), PASSWORD);

        String[] parts = token.split("\\.");
        char first = parts[2].charAt(0);
        parts[2] = (first == 'A' ? 'B' : 'A') + parts[2].substring(1);
        String tampered = String.join(".", parts);

        mockMvc.perform(get("/api/users/me").header("Authorization", bearer(tampered)))
                .andExpect(status().isUnauthorized());
    }

    // ================================================================ profile

    @Test
    void userCanViewAndUpdateOwnProfile() throws Exception {
        TestUser user = registerActiveUser();
        String token = loginToken(user.email(), PASSWORD);

        mockMvc.perform(get("/api/users/me").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(not(containsString(user.email()))))
                .andExpect(jsonPath("$.accountStatus").value("ACTIVE"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        mockMvc.perform(put("/api/users/me")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("fullName", "Ravi Patil"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Ravi Patil"));

        mockMvc.perform(put("/api/users/me")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("fullName", "Ravi 123"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.fullName").exists());
    }

    @Test
    void userCanChangePasswordOnlyWithCorrectCurrentPassword() throws Exception {
        TestUser user = registerActiveUser();
        String token = loginToken(user.email(), PASSWORD);
        String newPassword = "Newpass@456";

        changePassword(token, "Wrong@1234", newPassword).andExpect(status().isBadRequest());
        changePassword(token, PASSWORD, PASSWORD).andExpect(status().isBadRequest());
        changePassword(token, PASSWORD, "weak").andExpect(status().isBadRequest());

        changePassword(token, PASSWORD, newPassword).andExpect(status().isOk());

        login(user.email(), PASSWORD).andExpect(status().isUnauthorized());
        login(user.email(), newPassword).andExpect(status().isOk());
    }

    // ================================================================ role management

    @Test
    void userCanAddAndRemoveRolesButNeverAdmin() throws Exception {
        TestUser user = registerActiveUser();
        String token = loginToken(user.email(), PASSWORD);

        addRole(token, "OWNER")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles.length()").value(2));

        mockMvc.perform(delete("/api/users/me/roles/RENTER").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles.length()").value(1))
                .andExpect(jsonPath("$.roles[0]").value("OWNER"));

        // not held, last role, and ADMIN are all refused
        mockMvc.perform(delete("/api/users/me/roles/RENTER").header("Authorization", bearer(token)))
                .andExpect(status().isBadRequest());
        mockMvc.perform(delete("/api/users/me/roles/OWNER").header("Authorization", bearer(token)))
                .andExpect(status().isBadRequest());
        mockMvc.perform(delete("/api/users/me/roles/ADMIN").header("Authorization", bearer(token)))
                .andExpect(status().isBadRequest());
        addRole(token, "ADMIN").andExpect(status().isBadRequest());
        addRole(token, "SUPERUSER").andExpect(status().isBadRequest());
    }

    // ================================================================ admin and account status

    @Test
    void adminCanLogInAndHasAdminRole() throws Exception {
        login(ADMIN_EMAIL, ADMIN_PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.roles[0]").value("ADMIN"));
    }

    @Test
    void onlyAdminCanChangeAccountStatus() throws Exception {
        TestUser target = registerActiveUser();
        TestUser other = registerActiveUser();
        long targetId = userId(target.email());

        mockMvc.perform(patch("/api/admin/users/" + targetId + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("accountStatus", "SUSPENDED"))))
                .andExpect(status().isUnauthorized());

        String ordinaryToken = loginToken(other.email(), PASSWORD);
        setStatus(ordinaryToken, targetId, "SUSPENDED").andExpect(status().isForbidden());
    }

    @Test
    void suspendedUserLosesAccessImmediatelyAndRegainsItWhenActivated() throws Exception {
        TestUser user = registerActiveUser();
        String userToken = loginToken(user.email(), PASSWORD);
        String adminToken = loginToken(ADMIN_EMAIL, ADMIN_PASSWORD);
        long userId = userId(user.email());

        mockMvc.perform(get("/api/users/me").header("Authorization", bearer(userToken))).andExpect(status().isOk());

        setStatus(adminToken, userId, "SUSPENDED")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountStatus").value("SUSPENDED"));

        mockMvc.perform(get("/api/users/me").header("Authorization", bearer(userToken)))
                .andExpect(status().isUnauthorized());
        login(user.email(), PASSWORD).andExpect(status().isForbidden());

        setStatus(adminToken, userId, "BLOCKED").andExpect(status().isOk());
        login(user.email(), PASSWORD).andExpect(status().isForbidden());

        setStatus(adminToken, userId, "ACTIVE").andExpect(status().isOk());
        mockMvc.perform(get("/api/users/me").header("Authorization", bearer(userToken))).andExpect(status().isOk());
        login(user.email(), PASSWORD).andExpect(status().isOk());
    }

    @Test
    void accountStatusRulesAreEnforced() throws Exception {
        String adminToken = loginToken(ADMIN_EMAIL, ADMIN_PASSWORD);
        TestUser active = registerActiveUser();
        long activeId = userId(active.email());

        // an account that has not verified email and mobile cannot be activated
        String pendingEmail = newEmail();
        register(pendingEmail, newMobile(), PASSWORD, null).andExpect(status().isCreated());
        setStatus(adminToken, userId(pendingEmail), "ACTIVE").andExpect(status().isBadRequest());

        // PENDING_VERIFICATION cannot be chosen and unknown values are rejected
        setStatus(adminToken, activeId, "PENDING_VERIFICATION").andExpect(status().isBadRequest());
        setStatus(adminToken, activeId, "DELETED").andExpect(status().isBadRequest());

        // unknown user
        setStatus(adminToken, 999_999_999L, "SUSPENDED").andExpect(status().isNotFound());

        // the admin account itself cannot be suspended
        setStatus(adminToken, userId(ADMIN_EMAIL), "SUSPENDED").andExpect(status().isBadRequest());
    }

    // ================================================================ helpers

    private ResultActions register(String email, String mobile, String password, List<String> roles) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("fullName", "Test User");
        body.put("email", email);
        body.put("mobile", mobile);
        body.put("password", password);
        if (roles != null) {
            body.put("roles", roles);
        }
        return mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(body)));
    }

    private ResultActions login(String identifier, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("identifier", identifier, "password", password))));
    }

    private String loginToken(String identifier, String password) throws Exception {
        String body = login(identifier, password)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode node = objectMapper.readTree(body);
        return node.get("token").asText();
    }

    private ResultActions sendOtpRequest(String path, String identifier) throws Exception {
        return mockMvc.perform(post(path)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("identifier", identifier))));
    }

    private ResultActions verifyRequest(String identifier, String otp) throws Exception {
        return mockMvc.perform(post("/api/auth/otp/verify")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("identifier", identifier, "otp", otp))));
    }

    private ResultActions otpLoginRequest(String identifier, String otp) throws Exception {
        return mockMvc.perform(post("/api/auth/login/otp")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("identifier", identifier, "otp", otp))));
    }

    private ResultActions changePassword(String token, String current, String next) throws Exception {
        return mockMvc.perform(put("/api/users/me/password")
                .header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("currentPassword", current, "newPassword", next))));
    }

    private ResultActions addRole(String token, String role) throws Exception {
        return mockMvc.perform(post("/api/users/me/roles")
                .header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("role", role))));
    }

    private ResultActions setStatus(String adminToken, long userId, String accountStatus) throws Exception {
        return mockMvc.perform(patch("/api/admin/users/" + userId + "/status")
                .header("Authorization", bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("accountStatus", accountStatus))));
    }

    /**
     * The real OTP is only printed in the console, so the tests replace the stored hash
     * with the hash of a known code. The OTP rules themselves are still the real ones.
     */
    private void setKnownOtp(String identifier, OtpType type) {
        User user = identifier.contains("@")
                ? userRepository.findByEmail(identifier).orElseThrow()
                : userRepository.findByMobile(identifier).orElseThrow();
        Otp otp = otpRepository.findByUserAndOtpType(user, type).orElseThrow();
        otp.setOtpHash(passwordEncoder.encode(KNOWN_OTP));
        otpRepository.save(otp);
    }

    private void verifyOtp(String identifier, OtpType type) throws Exception {
        setKnownOtp(identifier, type);
        verifyRequest(identifier, KNOWN_OTP).andExpect(status().isOk());
    }

    private TestUser registerActiveUser() throws Exception {
        String email = newEmail();
        String mobile = newMobile();
        register(email, mobile, PASSWORD, null).andExpect(status().isCreated());
        verifyOtp(email, OtpType.EMAIL_VERIFICATION);
        verifyOtp(mobile, OtpType.MOBILE_VERIFICATION);
        return new TestUser(email, mobile);
    }

    private long userId(String email) {
        return userRepository.findByEmail(email).orElseThrow().getId();
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }

    private String newEmail() {
        return "user" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
    }

    private String newMobile() {
        return "9" + String.format("%09d", ThreadLocalRandom.current().nextInt(1_000_000_000));
    }
}
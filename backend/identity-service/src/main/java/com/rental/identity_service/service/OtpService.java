package com.rental.identity_service.service;
import com.rental.identity_service.dto.UserResponse;
import com.rental.identity_service.entity.AccountStatus;
import com.rental.identity_service.entity.Otp;
import com.rental.identity_service.entity.OtpType;
import com.rental.identity_service.entity.User;
import com.rental.identity_service.exception.InvalidOtpException;
import com.rental.identity_service.exception.InvalidRequestException;
import com.rental.identity_service.exception.OtpLockedException;
import com.rental.identity_service.exception.OtpRateLimitException;
import com.rental.identity_service.repository.OtpRepository;
import com.rental.identity_service.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class OtpService {

    private static final String INVALID_OTP_MESSAGE = "Invalid or expired OTP";

    private final SecureRandom random = new SecureRandom();

    private final OtpRepository otpRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final OtpSender otpSender;

    private final long expiryMinutes;
    private final int maxAttempts;
    private final int maxResends;
    private final long resendCooldownSeconds;

    public OtpService(OtpRepository otpRepository,
                      UserRepository userRepository,
                      PasswordEncoder passwordEncoder,
                      OtpSender otpSender,
                      @Value("${app.otp.expiry-minutes}") long expiryMinutes,
                      @Value("${app.otp.max-attempts}") int maxAttempts,
                      @Value("${app.otp.max-resends}") int maxResends,
                      @Value("${app.otp.resend-cooldown-seconds}") long resendCooldownSeconds) {
        this.otpRepository = otpRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.otpSender = otpSender;
        this.expiryMinutes = expiryMinutes;
        this.maxAttempts = maxAttempts;
        this.maxResends = maxResends;
        this.resendCooldownSeconds = resendCooldownSeconds;
    }

    /** Called by registration: sends one OTP to the email and a separate OTP to the mobile number. */
    @Transactional
    public void sendVerificationOtps(User user) {
        issueOtp(user, OtpType.EMAIL_VERIFICATION, user.getEmail());
        issueOtp(user, OtpType.MOBILE_VERIFICATION, user.getMobile());
    }

    /** Sends an email or mobile verification OTP, depending on what the identifier is. */
    @Transactional
    public String sendVerificationOtp(String identifier) {
        String value = normalize(identifier);
        boolean isEmail = value.contains("@");

        findUser(value).ifPresent(user -> {
            boolean alreadyVerified = isEmail ? user.isEmailVerified() : user.isMobileVerified();
            if (!alreadyVerified) {
                issueOtp(user, isEmail ? OtpType.EMAIL_VERIFICATION : OtpType.MOBILE_VERIFICATION, value);
            }
        });
        return sentMessage(value);
    }

    @Transactional
    public String sendLoginOtp(String identifier) {
        String value = normalize(identifier);

        findUser(value).ifPresent(user -> issueOtp(user, OtpType.LOGIN, value));
        return sentMessage(value);
    }

    // noRollbackFor: the wrong-attempt counter must be saved even though an exception is thrown
    @Transactional(noRollbackFor = {InvalidOtpException.class, OtpLockedException.class})
    public void verifyVerificationOtp(String identifier, String code) {
        String value = normalize(identifier);
        boolean isEmail = value.contains("@");

        User user = findUser(value).orElseThrow(() -> new InvalidOtpException(INVALID_OTP_MESSAGE));
        checkOtp(user, isEmail ? OtpType.EMAIL_VERIFICATION : OtpType.MOBILE_VERIFICATION, code);

        if (isEmail) {
            user.setEmailVerified(true);
        } else {
            user.setMobileVerified(true);
        }
        if (user.isEmailVerified() && user.isMobileVerified()
                && user.getAccountStatus() == AccountStatus.PENDING_VERIFICATION) {
            user.setAccountStatus(AccountStatus.ACTIVE);
        }
        userRepository.save(user);
    }

    /** Checks a login OTP and returns the user. AuthService then checks the account status and issues the JWT. */
    @Transactional(noRollbackFor = {InvalidOtpException.class, OtpLockedException.class})
    public User verifyLoginOtp(String identifier, String code) {
        String value = normalize(identifier);

        User user = findUser(value).orElseThrow(() -> new InvalidOtpException(INVALID_OTP_MESSAGE));
        checkOtp(user, OtpType.LOGIN, code);
        return user;
    }

    @Transactional
    public String sendPasswordResetOtp(String email) {
        String value = normalize(email);

        if (!value.contains("@")) {
            throw new InvalidRequestException("A valid email address is required");
        }

        User user = userRepository.findByEmail(value)
                .orElseThrow(() -> new InvalidRequestException(
                        "If the account exists, a password-reset OTP will be sent"
                ));

        if (!user.isEmailVerified()) {
            throw new InvalidRequestException("Email address is not verified");
        }

        issueOtp(user, OtpType.PASSWORD_RESET, value);

        return "If the account exists, a password-reset OTP will be sent";
    }


    @Transactional(noRollbackFor = {
            InvalidOtpException.class,
            OtpLockedException.class
    })
    public void resetPassword(String email, String code, String newPassword) {
        String value = normalize(email);

        User user = userRepository.findByEmail(value)
                .orElseThrow(() -> new InvalidOtpException(INVALID_OTP_MESSAGE));

        if (!user.isEmailVerified()) {
            throw new InvalidRequestException("Email address is not verified");
        }

        checkOtp(user, OtpType.PASSWORD_RESET, code);

// Update the password
        user.setPasswordHash(passwordEncoder.encode(newPassword));

// Increment token version to invalidate old JWTs
        user.setTokenVersion(user.getTokenVersion() + 1);

        userRepository.save(user);
    }

    // ------------------------------------------------------------------ helpers

    private void issueOtp(User user, OtpType type, String destination) {
        LocalDateTime now = LocalDateTime.now();
        Otp otp = otpRepository.findByUserAndOtpType(user, type).orElse(null);

        if (otp == null) {
            otp = new Otp(user, type);
        } else {
            if (otp.getLastSentAt().plusSeconds(resendCooldownSeconds).isAfter(now)) {
                throw new OtpRateLimitException("Please wait before requesting another OTP");
            }

            boolean currentOtpStillActive = !otp.isUsed() && otp.getExpiresAt().isAfter(now);
            if (currentOtpStillActive) {
                if (otp.getAttempts() >= maxAttempts) {
                    throw new OtpLockedException("Too many incorrect attempts. Request a new OTP after the current one expires.");
                }
                if (otp.getResendCount() >= maxResends) {
                    throw new OtpRateLimitException("Resend limit reached. Try again after the current OTP expires.");
                }
                otp.setResendCount(otp.getResendCount() + 1);
            } else {
                otp.setResendCount(0);
            }
        }

        String code = String.format("%06d", random.nextInt(1_000_000));

        otp.setOtpHash(passwordEncoder.encode(code));
        otp.setExpiresAt(now.plusMinutes(expiryMinutes));
        otp.setLastSentAt(now);
        otp.setAttempts(0);
        otp.setUsed(false);
        otpRepository.save(otp);

        otpSender.send(destination, type, code);
    }

    private void checkOtp(User user, OtpType type, String code) {
        Otp otp = otpRepository.findByUserAndOtpType(user, type)
                .orElseThrow(() -> new InvalidOtpException(INVALID_OTP_MESSAGE));

        if (otp.isUsed() || otp.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new InvalidOtpException(INVALID_OTP_MESSAGE);
        }
        if (otp.getAttempts() >= maxAttempts) {
            throw new OtpLockedException("Too many incorrect attempts. Request a new OTP after the current one expires.");
        }

        if (!passwordEncoder.matches(code, otp.getOtpHash())) {
            otp.setAttempts(otp.getAttempts() + 1);
            otpRepository.save(otp);

            if (otp.getAttempts() >= maxAttempts) {
                throw new OtpLockedException("Too many incorrect attempts. Request a new OTP after the current one expires.");
            }
            throw new InvalidOtpException(INVALID_OTP_MESSAGE);
        }

        otp.setUsed(true);
        otpRepository.save(otp);
    }

    private Optional<User> findUser(String value) {
        return value.contains("@") ? userRepository.findByEmail(value) : userRepository.findByMobile(value);
    }

    private String normalize(String identifier) {
        String value = identifier.trim();
        return value.contains("@") ? value.toLowerCase() : value;
    }

    private String sentMessage(String value) {
        String masked = value.contains("@") ? UserResponse.maskEmail(value) : UserResponse.maskMobile(value);
        return "OTP sent to " + masked;
    }
}
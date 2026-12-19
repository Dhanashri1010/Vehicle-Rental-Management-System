package com.rental.identity_service.service;
import com.rental.identity_service.entity.OtpType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class ConsoleOtpSender implements OtpSender {

    private static final Logger log = LoggerFactory.getLogger(ConsoleOtpSender.class);

    @Override
    public void send(String destination, OtpType otpType, String otp) {
        log.info("[DEV ONLY] {} OTP for {} is {}", otpType, destination, otp);
    }
}
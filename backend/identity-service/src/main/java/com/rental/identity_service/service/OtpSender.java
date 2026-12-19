package com.rental.identity_service.service;


import com.rental.identity_service.entity.OtpType;

public interface OtpSender {

    /**
     * Delivers a plain OTP to the given email address or mobile number.
     * The OTP type tells the implementation which channel and message to use.
     */
    void send(String destination, OtpType otpType, String otp);
}

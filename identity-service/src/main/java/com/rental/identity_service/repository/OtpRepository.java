package com.rental.identity_service.repository;

import com.rental.identity_service.entity.Otp;
import com.rental.identity_service.entity.OtpType;
import com.rental.identity_service.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OtpRepository extends JpaRepository<Otp,Long> {
    Optional<Otp> findByUserAndOtpType(User user, OtpType otpType);
}


package com.rental.identity_service.dto;

import com.rental.identity_service.entity.AccountStatus;
import com.rental.identity_service.entity.User;

import java.time.LocalDateTime;

/**
 * Non-sensitive public host summary shown on vehicle details pages.
 */
public record PublicHostResponse(
        Long id,
        String fullName,
        boolean verified,
        LocalDateTime memberSince
) {
    public static PublicHostResponse from(User user) {
        boolean isVerified = user.getAccountStatus() == AccountStatus.ACTIVE
                && user.isEmailVerified()
                && user.isMobileVerified();
        return new PublicHostResponse(
                user.getId(),
                user.getFullName(),
                isVerified,
                user.getCreatedAt()
        );
    }
}

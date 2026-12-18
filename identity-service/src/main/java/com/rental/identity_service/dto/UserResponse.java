package com.rental.identity_service.dto;


import com.rental.identity_service.entity.AccountStatus;
import com.rental.identity_service.entity.Role;
import com.rental.identity_service.entity.User;

import lombok.Getter;
import lombok.Setter;

import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

@Getter
@Setter
public class UserResponse {

    private Long id;
    private String fullName;
    private String email;
    private String mobile;
    private Set<String> roles;
    private AccountStatus accountStatus;
    private boolean emailVerified;
    private boolean mobileVerified;

    public UserResponse() {
    }

    public UserResponse(Long id, String fullName, String email,
                        String mobile, Set<String> roles,
                        AccountStatus accountStatus,
                        boolean emailVerified, boolean mobileVerified) {

        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.mobile = mobile;
        this.roles = roles;
        this.accountStatus = accountStatus;
        this.emailVerified = emailVerified;
        this.mobileVerified = mobileVerified;
    }

    public static UserResponse from(User user) {

        Set<String> roleNames = user.getRoles().stream()
                .map(Role::getName)
                .collect(Collectors.toCollection(TreeSet::new));

        return new UserResponse(
                user.getId(),
                user.getFullName(),
                maskEmail(user.getEmail()),
                maskMobile(user.getMobile()),
                roleNames,
                user.getAccountStatus(),
                user.isEmailVerified(),
                user.isMobileVerified()
        );
    }

    public static String maskEmail(String email) {

        int at = email.indexOf('@');

        if (at <= 0) {
            return "*****";
        }

        return email.charAt(0) + "*****" + email.substring(at);
    }

    public static String maskMobile(String mobile) {

        if (mobile.length() <= 4) {
            return "******";
        }

        return "******" + mobile.substring(mobile.length() - 4);
    }
}
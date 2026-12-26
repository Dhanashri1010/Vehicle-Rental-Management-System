package com.rental.identity_service.controller;

import com.rental.identity_service.dto.UpdateStatusRequest;
import com.rental.identity_service.dto.UserResponse;
import com.rental.identity_service.service.UserService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/users")
public class AdminController {

    private final UserService userService;

    public AdminController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public List<UserResponse> listUsers(@RequestParam(required = false) String role) {
        return userService.listUsers(role);
    }

    @PatchMapping("/{id}/status")
    public UserResponse updateAccountStatus(@PathVariable Long id,
                                            @Valid @RequestBody UpdateStatusRequest request) {
        return userService.updateAccountStatus(id, request.getAccountStatus());
    }
}
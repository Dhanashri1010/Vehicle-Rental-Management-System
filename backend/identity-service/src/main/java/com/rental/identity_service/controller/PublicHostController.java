package com.rental.identity_service.controller;

import com.rental.identity_service.dto.PublicHostResponse;
import com.rental.identity_service.service.UserService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users/hosts")
public class PublicHostController {

    private final UserService userService;

    public PublicHostController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/{id}")
    public PublicHostResponse getPublicHost(@PathVariable Long id) {
        return userService.getPublicHostProfile(id);
    }
}

package com.trustlens.controller;

import com.trustlens.dto.UpdateProfileRequest;
import com.trustlens.dto.UserProfileResponse;
import com.trustlens.entity.User;
import com.trustlens.service.AuthService;
import com.trustlens.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/**
 * Endpoints for viewing and updating the authenticated user's profile.
 */
@RestController
@RequestMapping("/api/user")
public class UserController {

    private final UserService userService;
    private final AuthService authService;

    public UserController(UserService userService, AuthService authService) {
        this.userService = userService;
        this.authService = authService;
    }

    @GetMapping("/profile")
    public ResponseEntity<UserProfileResponse> getProfile(Authentication authentication) {
        User user = authService.getUserByEmail(authentication.getName());
        return ResponseEntity.ok(userService.getProfile(user));
    }

    @PutMapping("/profile")
    public ResponseEntity<UserProfileResponse> updateProfile(
            Authentication authentication,
            @Valid @RequestBody UpdateProfileRequest request) {
        User user = authService.getUserByEmail(authentication.getName());
        return ResponseEntity.ok(userService.updateProfile(user, request));
    }
}

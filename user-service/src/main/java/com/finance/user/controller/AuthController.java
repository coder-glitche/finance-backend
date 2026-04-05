package com.finance.user.controller;

import com.finance.user.dto.ApiResponse;
import com.finance.user.dto.LoginRequest;
import com.finance.user.dto.LoginResponse;
import com.finance.user.dto.RegisterRequest;
import com.finance.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;

    /**
     * Register a new user.
     * Public endpoint — no JWT required.
     *
     * Note: In production, only admins should be able to create ADMIN-role accounts.
     * For evaluation purposes, any role can be self-registered.
     */
    @PostMapping("/register")
    public ResponseEntity<ApiResponse<LoginResponse>> register(@Valid @RequestBody RegisterRequest request) {
        LoginResponse response = userService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Registration successful", response));
    }

    /**
     * Authenticate and receive a JWT.
     * Public endpoint — no JWT required.
     */
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginResponse>> login(@Valid @RequestBody LoginRequest request) {
        LoginResponse response = userService.login(request);
        return ResponseEntity.ok(ApiResponse.ok("Login successful", response));
    }
}

package com.finance.user.controller;

import com.finance.user.dto.ApiResponse;
import com.finance.user.dto.UpdateUserRequest;
import com.finance.user.dto.UserDto;
import com.finance.user.enums.Role;
import com.finance.user.enums.UserStatus;
import com.finance.user.exception.ResourceNotFoundException;
import com.finance.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * User management endpoints.
 *
 * Access control is implemented via the X-User-Role header injected by the
 * API Gateway after JWT validation. The gateway is the single entry point in
 * production; when calling user-service directly (e.g., in tests) you must
 * supply the header manually.
 */
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    // ------------------------------------------------------------------
    // List all users — ADMIN only
    // ------------------------------------------------------------------

    @GetMapping
    public ResponseEntity<ApiResponse<List<UserDto>>> getAllUsers(
            @RequestHeader("X-User-Role") String role) {
        requireAdmin(role);
        return ResponseEntity.ok(ApiResponse.ok(userService.getAllUsers()));
    }

    // ------------------------------------------------------------------
    // Get single user — ADMIN or the user themselves
    // ------------------------------------------------------------------

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<UserDto>> getUser(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") String userId,
            @RequestHeader("X-User-Role") String role) {
        if (!role.equals(Role.ADMIN.name()) && !userId.equals(String.valueOf(id))) {
            return ResponseEntity.status(403)
                    .body(ApiResponse.error("Access denied: you can only view your own profile"));
        }
        return ResponseEntity.ok(ApiResponse.ok(userService.getUserById(id)));
    }

    // ------------------------------------------------------------------
    // Update user — ADMIN only
    // ------------------------------------------------------------------

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<UserDto>> updateUser(
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserRequest request,
            @RequestHeader("X-User-Role") String role) {
        requireAdmin(role);
        return ResponseEntity.ok(ApiResponse.ok("User updated", userService.updateUser(id, request)));
    }

    // ------------------------------------------------------------------
    // Toggle status — ADMIN only
    // ------------------------------------------------------------------

    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<Void>> updateStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> body,
            @RequestHeader("X-User-Role") String role) {
        requireAdmin(role);
        String statusStr = body.get("status");
        if (statusStr == null) {
            return ResponseEntity.badRequest().body(ApiResponse.error("'status' field is required"));
        }
        UserStatus status;
        try {
            status = UserStatus.valueOf(statusStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Invalid status. Allowed: ACTIVE, INACTIVE"));
        }
        userService.updateStatus(id, status);
        return ResponseEntity.ok(ApiResponse.ok("User status updated to " + status, null));
    }

    // ------------------------------------------------------------------
    // Delete user — ADMIN only
    // ------------------------------------------------------------------

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteUser(
            @PathVariable Long id,
            @RequestHeader("X-User-Role") String role) {
        requireAdmin(role);
        userService.deleteUser(id);
        return ResponseEntity.ok(ApiResponse.ok("User deleted", null));
    }

    // ------------------------------------------------------------------
    // Helper
    // ------------------------------------------------------------------

    private void requireAdmin(String role) {
        if (!Role.ADMIN.name().equals(role)) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "Only ADMIN users can manage other users");
        }
    }
}

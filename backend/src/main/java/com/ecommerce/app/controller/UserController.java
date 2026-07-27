package com.ecommerce.app.controller;

import com.ecommerce.app.config.CustomUserDetails;
import com.ecommerce.app.dto.RegisterRequest;
import com.ecommerce.app.dto.UpdateUserRequest;
import com.ecommerce.app.dto.UserDto;
import com.ecommerce.app.service.AuthService;
import com.ecommerce.app.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@Slf4j
public class UserController {

    private final UserService userService;
    private final AuthService authService;

    @GetMapping("/profile")
    public ResponseEntity<?> getProfile(@AuthenticationPrincipal CustomUserDetails user) {
        try {
            if (user == null) {
                Map<String, String> err = new HashMap<>();
                err.put("message", "Unauthorized: Please login");
                return ResponseEntity.status(401).body(err);
            }
            log.info("Fetching profile for user: {}", user.getEmail());
            UserDto profile = userService.getUserProfile(user.getUserId());
            return ResponseEntity.ok(profile);
        } catch (Exception e) {
            log.error("Error fetching profile", e);
            Map<String, String> err = new HashMap<>();
            err.put("message", e.getMessage());
            return ResponseEntity.status(500).body(err);
        }
    }

    @PutMapping("/profile")
    public ResponseEntity<?> updateProfile(@AuthenticationPrincipal CustomUserDetails user,
                                            @Valid @RequestBody UpdateUserRequest request) {
        try {
            if (user == null) {
                Map<String, String> err = new HashMap<>();
                err.put("message", "Unauthorized: Please login");
                return ResponseEntity.status(401).body(err);
            }
            log.info("Updating profile for user: {}", user.getEmail());
            UserDto updated = userService.updateUserProfile(user.getUserId(), request);
            return ResponseEntity.ok(updated);
        } catch (Exception e) {
            log.error("Error updating profile", e);
            Map<String, String> err = new HashMap<>();
            err.put("message", e.getMessage());
            return ResponseEntity.status(500).body(err);
        }
    }

    @DeleteMapping("/profile")
    public ResponseEntity<?> deleteAccount(@AuthenticationPrincipal CustomUserDetails user) {
        try {
            if (user == null) {
                Map<String, String> err = new HashMap<>();
                err.put("message", "Unauthorized: Please login");
                return ResponseEntity.status(401).body(err);
            }
            log.info("Deleting account for user: {}", user.getEmail());
            userService.deleteUserAccount(user.getUserId());
            Map<String, String> res = new HashMap<>();
            res.put("message", "Account deleted successfully");
            return ResponseEntity.ok(res);
        } catch (Exception e) {
            log.error("Error deleting account", e);
            Map<String, String> err = new HashMap<>();
            err.put("message", e.getMessage());
            return ResponseEntity.status(500).body(err);
        }
    }

    @PostMapping("/admins")
    public ResponseEntity<?> createAdmin(@AuthenticationPrincipal CustomUserDetails user,
                                         @Valid @RequestBody RegisterRequest request) {
        try {
            if (user == null) {
                Map<String, String> err = new HashMap<>();
                err.put("message", "Unauthorized: Please login");
                return ResponseEntity.status(401).body(err);
            }

            UserDto created = authService.registerAdmin(request);
            Map<String, Object> res = new HashMap<>();
            res.put("message", "Admin created successfully");
            res.put("admin", created);
            return ResponseEntity.ok(res);
        } catch (Exception e) {
            log.error("Error creating admin", e);
            Map<String, String> err = new HashMap<>();
            err.put("message", e.getMessage());
            return ResponseEntity.status(500).body(err);
        }
    }
}

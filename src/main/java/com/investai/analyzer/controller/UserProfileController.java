package com.investai.analyzer.controller;

import com.investai.analyzer.model.dto.UserProfileRequest;
import com.investai.analyzer.model.entity.UserProfile;
import com.investai.analyzer.service.UserProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Tag(name = "User Profile", description = "Create and manage user financial profiles")
public class UserProfileController {

    private final UserProfileService userProfileService;

    @PostMapping
    @Operation(summary = "Create or update a user profile")
    public ResponseEntity<UserProfile> createOrUpdate(@Valid @RequestBody UserProfileRequest request) {
        return ResponseEntity.ok(userProfileService.createOrUpdate(request));
    }

    @GetMapping("/{email}")
    @Operation(summary = "Get user profile by email")
    public ResponseEntity<UserProfile> getByEmail(@PathVariable String email) {
        return ResponseEntity.ok(userProfileService.getByEmail(email));
    }
}

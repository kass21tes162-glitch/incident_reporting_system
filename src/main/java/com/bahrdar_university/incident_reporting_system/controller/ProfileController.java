package com.bahrdar_university.incident_reporting_system.controller;

import com.bahrdar_university.incident_reporting_system.dto.UserDtos.ChangePasswordRequest;
import com.bahrdar_university.incident_reporting_system.dto.UserDtos.ProfileUpdateRequest;
import com.bahrdar_university.incident_reporting_system.dto.UserDtos.UserDto;
import com.bahrdar_university.incident_reporting_system.security.UserPrincipal;
import com.bahrdar_university.incident_reporting_system.service.interfaces.IUserService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final IUserService userService;

    public ProfileController(IUserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public UserDto get(@AuthenticationPrincipal UserPrincipal principal) {
        return userService.me(principal);
    }

    @PutMapping
    public UserDto update(@AuthenticationPrincipal UserPrincipal principal,
                          @Valid @RequestBody ProfileUpdateRequest request) {
        return userService.updateProfile(principal, request);
    }

    @PutMapping("/password")
    public ResponseEntity<Void> changePassword(@AuthenticationPrincipal UserPrincipal principal,
                                               @Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(principal, request);
        return ResponseEntity.noContent().build();
    }
}

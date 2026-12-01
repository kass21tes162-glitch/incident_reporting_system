package com.bahrdar_university.incident_reporting_system.controller;

import com.bahrdar_university.incident_reporting_system.dto.PageResponse;
import com.bahrdar_university.incident_reporting_system.dto.UserDtos.*;
import com.bahrdar_university.incident_reporting_system.entity.AccountStatus;
import com.bahrdar_university.incident_reporting_system.entity.Role;
import com.bahrdar_university.incident_reporting_system.security.UserPrincipal;
import com.bahrdar_university.incident_reporting_system.service.interfaces.IUserService;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@AllArgsConstructor
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {

    private final IUserService userService;

    @GetMapping("/users")
    public PageResponse<UserDto> list(@RequestParam(required = false) String q,
                                      @RequestParam(required = false) Role role,
                                      @RequestParam(required = false) AccountStatus status,
                                      @RequestParam(defaultValue = "0") int page,
                                      @RequestParam(defaultValue = "10") int size) {
        return userService.search(q, role, status, page, size);
    }

    @GetMapping("/users/{id}")
    public UserDto get(@PathVariable Long id) {
        return userService.get(id);
    }

    @PostMapping("/users")
    public ResponseEntity<UserDto> create(@Valid @RequestBody CreateUserRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.adminCreate(request));
    }

    @PutMapping("/users/{id}")
    public UserDto update(@AuthenticationPrincipal UserPrincipal principal,
                          @PathVariable Long id,
                          @Valid @RequestBody UpdateUserRequest request) {
        return userService.adminUpdate(principal, id, request);
    }

    @PatchMapping("/users/{id}/status")
    public UserDto setStatus(@AuthenticationPrincipal UserPrincipal principal,
                             @PathVariable Long id,
                             @Valid @RequestBody StatusRequest request) {
        return userService.setStatus(principal, id, request.status());
    }

    @PutMapping("/users/{id}/password")
    public ResponseEntity<Void> resetPassword(@PathVariable Long id,
                                              @Valid @RequestBody ResetPasswordRequest request) {
        userService.resetPassword(id, request.newPassword());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/officers")
    public List<OfficerDto> officers() {
        return userService.activeOfficers();
    }
}

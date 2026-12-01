package com.bahrdar_university.incident_reporting_system.dto;

import com.bahrdar_university.incident_reporting_system.entity.AccountStatus;
import com.bahrdar_university.incident_reporting_system.entity.Role;
import com.bahrdar_university.incident_reporting_system.entity.User;
import jakarta.validation.constraints.*;

import java.time.LocalDateTime;

public final class UserDtos {

    private UserDtos() {
    }

    public static final String PASSWORD_RULE = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).{8,72}$";
    public static final String PASSWORD_MESSAGE =
            "Password must be 8-72 characters and include an uppercase letter, a lowercase letter and a digit";

    public record UserDto(Long id, String fullName, String email, Role role, String roleLabel,
                          AccountStatus accountStatus, String phone, LocalDateTime createdAt) {
        public static UserDto from(User u) {
            return new UserDto(u.getId(), u.getFullName(), u.getEmail(), u.getRole(), u.getRole().getLabel(),
                    u.getAccountStatus(), u.getPhone(), u.getCreatedAt());
        }
    }

    /** Minimal officer info for the assignment drop-down, with current workload. */
    public record OfficerDto(Long id, String fullName, String email, long activeIncidents) {
    }

    public record RegisterRequest(
            @NotBlank(message = "Full name is required") @Size(min = 2, max = 100, message = "Full name must be 2-100 characters") String fullName,
            @NotBlank(message = "Email is required") @Email(message = "Enter a valid email address") @Size(max = 150) String email,
            @NotBlank(message = "Password is required") @Pattern(regexp = PASSWORD_RULE, message = PASSWORD_MESSAGE) String password,
            @NotBlank(message = "Please confirm the password") String confirmPassword,
            @Size(max = 30, message = "Phone must be at most 30 characters") @Pattern(regexp = "^[0-9+()\\- ]*$", message = "Phone may contain digits, spaces, + ( ) - only") String phone) {
    }

    public record CreateUserRequest(
            @NotBlank(message = "Full name is required") @Size(min = 2, max = 100, message = "Full name must be 2-100 characters") String fullName,
            @NotBlank(message = "Email is required") @Email(message = "Enter a valid email address") @Size(max = 150) String email,
            @NotBlank(message = "Password is required") @Pattern(regexp = PASSWORD_RULE, message = PASSWORD_MESSAGE) String password,
            @NotNull(message = "Role is required") Role role,
            @Size(max = 30) @Pattern(regexp = "^[0-9+()\\- ]*$", message = "Phone may contain digits, spaces, + ( ) - only") String phone) {
    }

    public record UpdateUserRequest(
            @NotBlank(message = "Full name is required") @Size(min = 2, max = 100, message = "Full name must be 2-100 characters") String fullName,
            @Size(max = 30) @Pattern(regexp = "^[0-9+()\\- ]*$", message = "Phone may contain digits, spaces, + ( ) - only") String phone,
            @NotNull(message = "Role is required") Role role) {
    }

    public record StatusRequest(@NotNull(message = "Status is required") AccountStatus status) {
    }

    public record ResetPasswordRequest(
            @NotBlank(message = "Password is required") @Pattern(regexp = PASSWORD_RULE, message = PASSWORD_MESSAGE) String newPassword) {
    }

    public record ProfileUpdateRequest(
            @NotBlank(message = "Full name is required") @Size(min = 2, max = 100, message = "Full name must be 2-100 characters") String fullName,
            @Size(max = 30) @Pattern(regexp = "^[0-9+()\\- ]*$", message = "Phone may contain digits, spaces, + ( ) - only") String phone) {
    }

    public record ChangePasswordRequest(
            @NotBlank(message = "Current password is required") String currentPassword,
            @NotBlank(message = "New password is required") @Pattern(regexp = PASSWORD_RULE, message = PASSWORD_MESSAGE) String newPassword,
            @NotBlank(message = "Please confirm the new password") String confirmPassword) {
    }
}

package com.bahrdar_university.incident_reporting_system.service.interfaces;

import com.bahrdar_university.incident_reporting_system.dto.PageResponse;
import com.bahrdar_university.incident_reporting_system.dto.UserDtos.*;
import com.bahrdar_university.incident_reporting_system.entity.AccountStatus;
import com.bahrdar_university.incident_reporting_system.entity.Role;
import com.bahrdar_university.incident_reporting_system.security.UserPrincipal;

import java.util.List;

public interface IUserService {
    UserDto register(RegisterRequest r);
    UserDto adminCreate(CreateUserRequest r);
    PageResponse<UserDto> search(String q, Role role, AccountStatus status, int page, int size);
    UserDto get(Long id);
    UserDto adminUpdate(UserPrincipal actor, Long id, UpdateUserRequest r);
    UserDto setStatus(UserPrincipal actor, Long id, AccountStatus status);
    void resetPassword(Long id, String newPassword);
    List<OfficerDto> activeOfficers();
    UserDto me(UserPrincipal principal);
    UserDto updateProfile(UserPrincipal principal, ProfileUpdateRequest r);
    void changePassword(UserPrincipal principal, ChangePasswordRequest r);
}

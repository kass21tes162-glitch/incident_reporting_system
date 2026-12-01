package com.bahrdar_university.incident_reporting_system.service.impl;

import com.bahrdar_university.incident_reporting_system.dto.PageResponse;
import com.bahrdar_university.incident_reporting_system.dto.UserDtos.*;
import com.bahrdar_university.incident_reporting_system.entity.AccountStatus;
import com.bahrdar_university.incident_reporting_system.entity.IncidentStatus;
import com.bahrdar_university.incident_reporting_system.entity.Role;
import com.bahrdar_university.incident_reporting_system.entity.User;
import com.bahrdar_university.incident_reporting_system.exception.ApiException;
import com.bahrdar_university.incident_reporting_system.repository.IncidentRepository;
import com.bahrdar_university.incident_reporting_system.repository.UserRepository;
import com.bahrdar_university.incident_reporting_system.repository.UserSpecs;
import com.bahrdar_university.incident_reporting_system.security.CurrentUser;
import com.bahrdar_university.incident_reporting_system.security.UserPrincipal;
import com.bahrdar_university.incident_reporting_system.service.interfaces.IUserService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class UserService implements IUserService {

    private static final Set<IncidentStatus> ACTIVE_WORK = EnumSet.of(IncidentStatus.ASSIGNED, IncidentStatus.IN_PROGRESS);

    private final UserRepository users;
    private final IncidentRepository incidents;
    private final PasswordEncoder encoder;
    private final CurrentUser currentUser;

    public UserService(UserRepository users, IncidentRepository incidents,
                       PasswordEncoder encoder, CurrentUser currentUser) {
        this.users = users;
        this.incidents = incidents;
        this.encoder = encoder;
        this.currentUser = currentUser;
    }

    // ---------- public self-registration (students only) ----------

    @Transactional
    public UserDto register(RegisterRequest r) {
        if (!r.password().equals(r.confirmPassword())) {
            throw ApiException.badRequest("Passwords do not match.");
        }
        return UserDto.from(createUser(r.fullName(), r.email(), r.password(), Role.STUDENT, r.phone()));
    }

    // ---------- administrator operations ----------

    @Transactional
    public UserDto adminCreate(CreateUserRequest r) {
        return UserDto.from(createUser(r.fullName(), r.email(), r.password(), r.role(), r.phone()));
    }

    @Transactional(readOnly = true)
    public PageResponse<UserDto> search(String q, Role role, AccountStatus status, int page, int size) {
        PageRequest pr = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, 100),
                Sort.by(Sort.Direction.ASC, "fullName").and(Sort.by("id")));
        return PageResponse.of(users.findAll(UserSpecs.filter(q, role, status), pr), UserDto::from);
    }

    @Transactional(readOnly = true)
    public UserDto get(Long id) {
        return UserDto.from(find(id));
    }

    @Transactional
    public UserDto adminUpdate(UserPrincipal actor, Long id, UpdateUserRequest r) {
        User target = find(id);
        boolean roleChange = target.getRole() != r.role();
        if (roleChange) {
            if (target.getId().equals(actor.getId())) {
                throw ApiException.conflict("You cannot change your own role.");
            }
            if (target.getRole() == Role.STUDENT || r.role() == Role.STUDENT) {
                throw ApiException.badRequest("Student accounts cannot be converted to or from staff roles.");
            }
            if (target.getRole() == Role.OFFICER && incidents.countByAssignedOfficerIdAndStatusIn(id, ACTIVE_WORK) > 0) {
                throw ApiException.conflict("This officer still has active incidents. Reassign them first.");
            }
            if (target.getRole() == Role.ADMIN) {
                requireAnotherActiveAdmin(target);
            }
            target.setRole(r.role());
        }
        target.setFullName(r.fullName().trim());
        target.setPhone(blankToNull(r.phone()));
        return UserDto.from(users.save(target));
    }

    @Transactional
    public UserDto setStatus(UserPrincipal actor, Long id, AccountStatus status) {
        User target = find(id);
        if (target.getAccountStatus() == status) {
            return UserDto.from(target);
        }
        if (status == AccountStatus.INACTIVE) {
            if (target.getId().equals(actor.getId())) {
                throw ApiException.conflict("You cannot deactivate your own account.");
            }
            if (target.getRole() == Role.ADMIN) {
                requireAnotherActiveAdmin(target);
            }
        }
        target.setAccountStatus(status);
        return UserDto.from(users.save(target));
    }

    @Transactional
    public void resetPassword(Long id, String newPassword) {
        User target = find(id);
        target.setPasswordHash(encoder.encode(newPassword));
        users.save(target);
    }

    @Transactional(readOnly = true)
    public List<OfficerDto> activeOfficers() {
        return users.findByRoleAndAccountStatusOrderByFullNameAsc(Role.OFFICER, AccountStatus.ACTIVE).stream()
                .map(o -> new OfficerDto(o.getId(), o.getFullName(), o.getEmail(),
                        incidents.countByAssignedOfficerIdAndStatusIn(o.getId(), ACTIVE_WORK)))
                .toList();
    }

    // ---------- profile (any authenticated user, own data only) ----------

    @Transactional(readOnly = true)
    public UserDto me(UserPrincipal principal) {
        return UserDto.from(currentUser.load(principal));
    }

    @Transactional
    public UserDto updateProfile(UserPrincipal principal, ProfileUpdateRequest r) {
        User u = currentUser.load(principal);
        u.setFullName(r.fullName().trim());
        u.setPhone(blankToNull(r.phone()));
        return UserDto.from(users.save(u));
    }

    @Transactional
    public void changePassword(UserPrincipal principal, ChangePasswordRequest r) {
        User u = currentUser.load(principal);
        if (!encoder.matches(r.currentPassword(), u.getPasswordHash())) {
            throw ApiException.badRequest("Current password is incorrect.");
        }
        if (!r.newPassword().equals(r.confirmPassword())) {
            throw ApiException.badRequest("New passwords do not match.");
        }
        if (encoder.matches(r.newPassword(), u.getPasswordHash())) {
            throw ApiException.badRequest("The new password must be different from the current one.");
        }
        u.setPasswordHash(encoder.encode(r.newPassword()));
        users.save(u);
    }

    // ---------- helpers ----------

    private User createUser(String fullName, String email, String rawPassword, Role role, String phone) {
        String normalized = email.trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmailIgnoreCase(normalized)) {
            throw ApiException.conflict("An account with this email already exists.");
        }
        User u = new User();
        u.setFullName(fullName.trim());
        u.setEmail(normalized);
        u.setPasswordHash(encoder.encode(rawPassword));
        u.setRole(role);
        u.setAccountStatus(AccountStatus.ACTIVE);
        u.setPhone(blankToNull(phone));
        return users.save(u);
    }

    private User find(Long id) {
        return users.findById(id).orElseThrow(() -> ApiException.notFound("User not found."));
    }

    private void requireAnotherActiveAdmin(User target) {
        if (target.isActive() && users.countByRoleAndAccountStatus(Role.ADMIN, AccountStatus.ACTIVE) <= 1) {
            throw ApiException.conflict("At least one active administrator is required.");
        }
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}

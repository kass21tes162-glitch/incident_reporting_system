package com.bahrdar_university.incident_reporting_system.security;

import com.bahrdar_university.incident_reporting_system.entity.User;
import com.bahrdar_university.incident_reporting_system.exception.ApiException;
import com.bahrdar_university.incident_reporting_system.repository.UserRepository;
import org.springframework.stereotype.Component;

@Component
public class CurrentUser {

    private final UserRepository users;

    public CurrentUser(UserRepository users) {
        this.users = users;
    }

    public User load(UserPrincipal principal) {
        return users.findById(principal.getId())
                .orElseThrow(() -> ApiException.notFound("Authenticated user not found."));
    }
}

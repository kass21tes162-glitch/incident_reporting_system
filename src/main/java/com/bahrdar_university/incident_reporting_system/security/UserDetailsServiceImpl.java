package com.bahrdar_university.incident_reporting_system.security;

import com.bahrdar_university.incident_reporting_system.entity.User;
import com.bahrdar_university.incident_reporting_system.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserDetailsServiceImpl implements UserDetailsService {

    private final UserRepository users;

    public UserDetailsServiceImpl(UserRepository users) {
        this.users = users;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = users.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new UsernameNotFoundException(
                        "No account found with email: " + email));
        if (!user.isActive()) {
            throw new UsernameNotFoundException("Account is inactive.");
        }
        return new UserPrincipal(user);
    }
}

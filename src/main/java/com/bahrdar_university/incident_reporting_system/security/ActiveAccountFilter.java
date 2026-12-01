package com.bahrdar_university.incident_reporting_system.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.bahrdar_university.incident_reporting_system.entity.User;
import com.bahrdar_university.incident_reporting_system.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;

public class ActiveAccountFilter extends OncePerRequestFilter {

    private final UserRepository users;
    private final ObjectMapper mapper;

    public ActiveAccountFilter(UserRepository users, ObjectMapper mapper) {
        this.users  = users;
        this.mapper = mapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI()
                .substring(request.getContextPath().length());
        return !path.startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain)
            throws ServletException, IOException {

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UserPrincipal principal) {
            Optional<User> current = users.findById(principal.getId());
            if (current.isEmpty()
                    || !current.get().isActive()
                    || current.get().getRole() != principal.getRole()) {
                SecurityContextHolder.clearContext();
                HttpSession session = request.getSession(false);
                if (session != null) {
                    session.invalidate();
                }
                JsonResponses.error(response, mapper, 401,
                        "Your session is no longer valid. Please sign in again.");
                return;
            }
        }
        chain.doFilter(request, response);
    }
}

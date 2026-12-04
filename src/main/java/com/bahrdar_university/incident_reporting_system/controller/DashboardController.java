package com.bahrdar_university.incident_reporting_system.controller;

import com.bahrdar_university.incident_reporting_system.dto.DashboardDtos.Dashboard;
import com.bahrdar_university.incident_reporting_system.security.UserPrincipal;
import com.bahrdar_university.incident_reporting_system.service.interfaces.IDashboardService;
import lombok.AllArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
@AllArgsConstructor
@RestController
public class DashboardController {

    private final IDashboardService service;
    @GetMapping("/api/dashboard")
    public Dashboard dashboard(@AuthenticationPrincipal UserPrincipal principal) {
        return service.build(principal);
    }
}

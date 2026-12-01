package com.bahrdar_university.incident_reporting_system.service.interfaces;

import com.bahrdar_university.incident_reporting_system.dto.DashboardDtos.Dashboard;
import com.bahrdar_university.incident_reporting_system.security.UserPrincipal;

public interface IDashboardService {
    Dashboard build(UserPrincipal principal);
}

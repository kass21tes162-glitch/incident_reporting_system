package com.bahrdar_university.incident_reporting_system.service.interfaces;

import com.bahrdar_university.incident_reporting_system.dto.IncidentDtos.*;
import com.bahrdar_university.incident_reporting_system.dto.PageResponse;
import com.bahrdar_university.incident_reporting_system.entity.Priority;
import com.bahrdar_university.incident_reporting_system.security.UserPrincipal;
import com.bahrdar_university.incident_reporting_system.service.impl.IncidentService.ImageContent;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface IIncidentService {
    Detail create(UserPrincipal principal, CreateRequest req, List<MultipartFile> files);
    PageResponse<Summary> search(UserPrincipal principal, Filter filter, int page, int size);
    Detail get(UserPrincipal principal, Long id);
    ImageContent loadImage(UserPrincipal principal, Long incidentId, Long imageId);
    String exportCsv(UserPrincipal principal, Filter filter);
    Detail changeStatus(UserPrincipal principal, Long id, StatusChangeRequest req);
    Detail assign(UserPrincipal principal, Long id, AssignRequest req);
    Detail setPriority(UserPrincipal principal, Long id, Priority priority);
    Detail setCategory(UserPrincipal principal, Long id, Long categoryId);
    Detail addNote(UserPrincipal principal, Long id, NoteRequest req);
}

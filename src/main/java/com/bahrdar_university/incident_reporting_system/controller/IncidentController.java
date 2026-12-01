package com.bahrdar_university.incident_reporting_system.controller;

import com.bahrdar_university.incident_reporting_system.dto.IncidentDtos.*;
import com.bahrdar_university.incident_reporting_system.dto.PageResponse;
import com.bahrdar_university.incident_reporting_system.security.UserPrincipal;
import com.bahrdar_university.incident_reporting_system.service.interfaces.IIncidentService;
import com.bahrdar_university.incident_reporting_system.service.impl.IncidentService.ImageContent;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

@RestController
public class IncidentController {

    private final IIncidentService service;

    public IncidentController(IIncidentService service) {
        this.service = service;
    }

    @PostMapping(value = "/api/incidents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<Detail> create(@AuthenticationPrincipal UserPrincipal principal,
                                         @Valid @ModelAttribute CreateRequest request,
                                         @RequestParam(value = "images", required = false) List<MultipartFile> images) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(principal, request, images));
    }

    @GetMapping("/api/incidents")
    public PageResponse<Summary> list(@AuthenticationPrincipal UserPrincipal principal,
                                      Filter filter,
                                      @RequestParam(defaultValue = "0") int page,
                                      @RequestParam(defaultValue = "10") int size) {
        return service.search(principal, filter, page, size);
    }

    @GetMapping("/api/incidents/{id}")
    public Detail get(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return service.get(principal, id);
    }

    @GetMapping("/api/incidents/{id}/images/{imageId}")
    public ResponseEntity<org.springframework.core.io.Resource> image(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @PathVariable Long imageId) {
        ImageContent content = service.loadImage(principal, id, imageId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(content.contentType()))
                .header("X-Content-Type-Options", "nosniff")
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"" + content.fileName() + "\"")
                .cacheControl(CacheControl.noStore())
                .body(content.resource());
    }

    @PostMapping("/api/incidents/{id}/status")
    public Detail changeStatus(@AuthenticationPrincipal UserPrincipal principal,
                               @PathVariable Long id,
                               @Valid @RequestBody StatusChangeRequest request) {
        return service.changeStatus(principal, id, request);
    }

    @PostMapping("/api/incidents/{id}/assign")
    @PreAuthorize("hasRole('ADMIN')")
    public Detail assign(@AuthenticationPrincipal UserPrincipal principal,
                         @PathVariable Long id,
                         @Valid @RequestBody AssignRequest request) {
        return service.assign(principal, id, request);
    }

    @PutMapping("/api/incidents/{id}/priority")
    @PreAuthorize("hasRole('ADMIN')")
    public Detail priority(@AuthenticationPrincipal UserPrincipal principal,
                           @PathVariable Long id,
                           @Valid @RequestBody PriorityRequest request) {
        return service.setPriority(principal, id, request.priority());
    }

    @PutMapping("/api/incidents/{id}/category")
    @PreAuthorize("hasRole('ADMIN')")
    public Detail category(@AuthenticationPrincipal UserPrincipal principal,
                           @PathVariable Long id,
                           @Valid @RequestBody CategoryChangeRequest request) {
        return service.setCategory(principal, id, request.categoryId());
    }

    @PostMapping("/api/incidents/{id}/updates")
    @PreAuthorize("hasAnyRole('OFFICER','ADMIN')")
    public Detail addNote(@AuthenticationPrincipal UserPrincipal principal,
                          @PathVariable Long id,
                          @Valid @RequestBody NoteRequest request) {
        return service.addNote(principal, id, request);
    }

    @GetMapping("/api/admin/incidents/export")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<byte[]> export(@AuthenticationPrincipal UserPrincipal principal, Filter filter) {
        String csv = service.exportCsv(principal, filter);
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"incidents-" + LocalDate.now() + ".csv\"")
                .cacheControl(CacheControl.noStore())
                .body(csv.getBytes(StandardCharsets.UTF_8));
    }
}

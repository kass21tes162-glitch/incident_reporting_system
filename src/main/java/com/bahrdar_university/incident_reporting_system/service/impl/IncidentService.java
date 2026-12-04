package com.bahrdar_university.incident_reporting_system.service.impl;

import com.bahrdar_university.incident_reporting_system.dto.IncidentDtos.*;
import com.bahrdar_university.incident_reporting_system.dto.PageResponse;
import com.bahrdar_university.incident_reporting_system.entity.*;
import com.bahrdar_university.incident_reporting_system.exception.ApiException;
import com.bahrdar_university.incident_reporting_system.repository.*;
import com.bahrdar_university.incident_reporting_system.util.CsvUtil;
import com.bahrdar_university.incident_reporting_system.security.CurrentUser;
import com.bahrdar_university.incident_reporting_system.security.UserPrincipal;
import com.bahrdar_university.incident_reporting_system.service.interfaces.IIncidentService;
import com.bahrdar_university.incident_reporting_system.service.model.ImageContent;
import com.bahrdar_university.incident_reporting_system.service.model.StoredImage;
import com.bahrdar_university.incident_reporting_system.service.model.ValidatedImage;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Incident lifecycle: create, review, assign, progress, resolve, close.
 * Every method re-checks the caller's role and data scope on the server.
 */
@Service
public class IncidentService implements IIncidentService {

    private static final DateTimeFormatter CSV_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final int EXPORT_LIMIT = 5000;

    private final IncidentRepository incidents;
    private final CategoryRepository categories;
    private final UserRepository users;
    private final IncidentImageRepository images;
    private final IncidentAssignmentRepository assignments;
    private final IncidentUpdateRepository updates;
    private final NotificationService notifications;
    private final ImageStorageService storage;
    private final IncidentMapper mapper;
    private final CurrentUser currentUser;

    public IncidentService(
            IncidentRepository incidents,
            CategoryRepository categories,
            UserRepository users,
            IncidentImageRepository images,
            IncidentAssignmentRepository assignments,
            IncidentUpdateRepository updates,
            NotificationService notifications,
            ImageStorageService storage,
            IncidentMapper mapper,
            CurrentUser currentUser) {
        this.incidents = incidents;
        this.categories = categories;
        this.users = users;
        this.images = images;
        this.assignments = assignments;
        this.updates = updates;
        this.notifications = notifications;
        this.storage = storage;
        this.mapper = mapper;
        this.currentUser = currentUser;
    }

    // ------------------------------------------------------------------ create

    @Transactional
    public Detail create(UserPrincipal principal, CreateRequest req, List<MultipartFile> files) {
        User reporter = currentUser.load(principal);
        if (reporter.getRole() != Role.STUDENT) {
            throw ApiException.forbidden("Only students can submit incident reports.");
        }
        IncidentCategory category = categories.findById(req.categoryId())
                .filter(IncidentCategory::isActive)
                .orElseThrow(() -> ApiException.badRequest("The selected category is not available."));
        if (req.incidentDatetime().isAfter(LocalDateTime.now().plusMinutes(5))) {
            throw ApiException.badRequest("The incident date and time cannot be in the future.");
        }
        // Validate all files first so nothing is written when any file is invalid.
        List<ValidatedImage> validated = storage.validate(files);

        Incident incident = new Incident();
        incident.setReporter(reporter);
        incident.setCategory(category);
        incident.setLocation(req.location().trim());
        incident.setIncidentDatetime(req.incidentDatetime());
        incident.setDescription(req.description().trim());
        incident.setPriority(Priority.MEDIUM);
        incident.setStatus(IncidentStatus.SUBMITTED);
        incidents.save(incident);

        for (ValidatedImage v : validated) {
            StoredImage stored = storage.store(v);
            deleteFileIfTransactionFails(stored.storedFileName());
            images.save(new IncidentImage(incident, stored.storedFileName(), stored.originalName(),
                    stored.contentType(), stored.size()));
        }

        addUpdate(incident, reporter, UpdateType.SUBMISSION, "Incident report submitted.", true);
        String ref = incident.getReference();
        notifications.notifyUser(reporter, incident, "Your report " + ref + " was received and is waiting for review.");
        notifications.notifyAdmins(incident, null, "New incident " + ref + " (" + category.getName() + ") at "
                + incident.getLocation() + " needs review.");
        return toDetail(incident, reporter);
    }

    private void deleteFileIfTransactionFails(String storedFileName) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status != STATUS_COMMITTED) {
                        storage.deleteQuietly(storedFileName);
                    }
                }
            });
        }
    }

    // ------------------------------------------------------------------ read

    @Transactional(readOnly = true)
    public PageResponse<Summary> search(UserPrincipal principal, Filter filter, int page, int size) {
        User user = currentUser.load(principal);
        Specification<Incident> spec = buildSpec(user, filter);
        PageRequest pr = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50), sortFor(filter.sort()));
        Page<Incident> result = incidents.findAll(spec, pr);
        return PageResponse.of(result, i -> mapper.toSummary(i, user.getRole()));
    }

    @Transactional(readOnly = true)
    public Detail get(UserPrincipal principal, Long id) {
        User user = currentUser.load(principal);
        return toDetail(loadVisible(user, id), user);
    }

    @Transactional(readOnly = true)
    public ImageContent loadImage(UserPrincipal principal, Long incidentId, Long imageId) {
        User user = currentUser.load(principal);
        Incident incident = loadVisible(user, incidentId);
        IncidentImage image = images.findByIdAndIncidentId(imageId, incident.getId())
                .orElseThrow(() -> ApiException.notFound("Image not found."));
        return new ImageContent(storage.load(image.getStoredFileName()), image.getContentType(),
                image.getStoredFileName());
    }

    @Transactional(readOnly = true)
    public String exportCsv(UserPrincipal principal, Filter filter) {
        User user = currentUser.load(principal);
        if (user.getRole() != Role.ADMIN) {
            throw ApiException.forbidden("Only administrators can export reports.");
        }
        List<Incident> rows = incidents.findAll(buildSpec(user, filter),
                PageRequest.of(0, EXPORT_LIMIT, sortFor(filter.sort()))).getContent();
        StringBuilder sb = new StringBuilder();
        sb.append('\uFEFF'); // BOM so Excel opens UTF-8 correctly
        sb.append(CsvUtil.row(List.of("Reference", "Category", "Location", "Incident date", "Priority", "Status",
                "Reporter", "Assigned officer", "Reported at", "Closed at")));
        for (Incident i : rows) {
            sb.append(CsvUtil.row(List.of(
                    i.getReference(),
                    i.getCategory().getName(),
                    i.getLocation(),
                    i.getIncidentDatetime().format(CSV_TIME),
                    i.getPriority().getLabel(),
                    i.getStatus().getLabel(),
                    i.getReporter().getFullName(),
                    i.getAssignedOfficer() == null ? "" : i.getAssignedOfficer().getFullName(),
                    i.getCreatedAt().format(CSV_TIME),
                    i.getClosedAt() == null ? "" : i.getClosedAt().format(CSV_TIME))));
        }
        return sb.toString();
    }

    // ------------------------------------------------------------------ workflow

    @Transactional
    public Detail changeStatus(UserPrincipal principal, Long id, StatusChangeRequest req) {
        User actor = currentUser.load(principal);
        if (actor.getRole() == Role.STUDENT) {
            throw ApiException.forbidden("Students cannot change the status of a report.");
        }
        Incident incident = loadVisible(actor, id);
        IncidentStatus from = incident.getStatus();
        IncidentStatus to = req.status();

        if (!WorkflowPolicy.canTransition(actor.getRole(), from, to)) {
            throw ApiException.conflict("This change is not allowed: " + from.getLabel() + " \u2192 " + to.getLabel() + ".");
        }
        String note = clean(req.note());
        if (WorkflowPolicy.noteRequired(from, to) && note == null) {
            throw ApiException.badRequest("Please add a note explaining this change.");
        }

        incident.setStatus(to);
        if (to == IncidentStatus.CLOSED) {
            incident.setClosedAt(LocalDateTime.now());
        }
        incidents.save(incident);

        addUpdate(incident, actor, UpdateType.STATUS_CHANGE,
                "Status changed from " + from.getLabel() + " to " + to.getLabel() + ".", true, to);
        if (note != null) {
            boolean visible = req.visibleToReporter() == null || req.visibleToReporter();
            addUpdate(incident, actor, UpdateType.NOTE, note, visible, to);
        }
        notifyStatusChange(incident, actor, from, to);
        return toDetail(incident, actor);
    }

    private void notifyStatusChange(Incident incident, User actor, IncidentStatus from, IncidentStatus to) {
        String ref = incident.getReference();
        User reporter = incident.getReporter();
        User officer = incident.getAssignedOfficer();
        switch (to) {
            case UNDER_REVIEW -> notifications.notifyUser(reporter, incident,
                    "Your report " + ref + " is now under review.");
            case IN_PROGRESS -> {
                if (from == IncidentStatus.RESOLVED) {
                    notifications.notifyUser(officer, incident,
                            ref + " was sent back for further work. Check the administrator's note.");
                    notifications.notifyUser(reporter, incident, "Work on your report " + ref + " has resumed.");
                } else {
                    notifications.notifyUser(reporter, incident, "Work has started on your report " + ref + ".");
                    notifications.notifyAdmins(incident, actor.getId(),
                            actor.getFullName() + " started work on " + ref + ".");
                }
            }
            case RESOLVED -> {
                notifications.notifyUser(reporter, incident, "Your report " + ref + " was marked as resolved.");
                notifications.notifyAdmins(incident, actor.getId(),
                        actor.getFullName() + " completed " + ref + " and it is ready for your review.");
            }
            case CLOSED -> {
                notifications.notifyUser(reporter, incident, "Your report " + ref + " has been closed.");
                notifications.notifyUser(officer, incident, ref + " was closed by the administrator.");
            }
            default -> {
            }
        }
    }

    @Transactional
    public Detail assign(UserPrincipal principal, Long id, AssignRequest req) {
        User admin = currentUser.load(principal);
        requireAdmin(admin);
        Incident incident = loadVisible(admin, id);

        if (!WorkflowPolicy.canAssign(incident.getStatus())) {
            String hint = incident.getStatus() == IncidentStatus.SUBMITTED
                    ? "Start the review first, then assign an officer."
                    : "Resolved or closed incidents cannot be assigned.";
            throw ApiException.conflict(hint);
        }
        User officer = users.findById(req.officerId())
                .filter(u -> u.getRole() == Role.OFFICER && u.isActive())
                .orElseThrow(() -> ApiException.badRequest("The selected officer is not available."));
        User previous = incident.getAssignedOfficer();
        if (previous != null && previous.getId().equals(officer.getId())
                && incident.getStatus() == IncidentStatus.ASSIGNED) {
            throw ApiException.conflict("This incident is already assigned to that officer.");
        }

        String note = clean(req.note());
        incident.setAssignedOfficer(officer);
        incident.setStatus(IncidentStatus.ASSIGNED);
        incidents.save(incident);
        assignments.save(new IncidentAssignment(incident, officer, admin, note));

        addUpdate(incident, admin, UpdateType.ASSIGNMENT,
                previous == null ? "Assigned to a security officer." : "Reassigned to a security officer.", true,
                IncidentStatus.ASSIGNED);
        if (note != null) {
            addUpdate(incident, admin, UpdateType.NOTE, "Assignment instructions: " + note, false,
                    IncidentStatus.ASSIGNED);
        }

        String ref = incident.getReference();
        notifications.notifyUser(officer, incident, "You were assigned to " + ref + " ("
                + incident.getCategory().getName() + ").");
        notifications.notifyUser(incident.getReporter(), incident,
                "Your report " + ref + " was assigned to a security officer.");
        if (previous != null && !previous.getId().equals(officer.getId())) {
            notifications.notifyUser(previous, incident, ref + " was reassigned to another officer.");
        }
        return toDetail(incident, admin);
    }

    @Transactional
    public Detail setPriority(UserPrincipal principal, Long id, Priority priority) {
        User admin = currentUser.load(principal);
        requireAdmin(admin);
        Incident incident = loadVisible(admin, id);
        if (!WorkflowPolicy.canEditTriage(incident.getStatus())) {
            throw ApiException.conflict("Closed incidents cannot be changed.");
        }
        Priority old = incident.getPriority();
        if (old == priority) {
            throw ApiException.badRequest("The priority is already " + priority.getLabel() + ".");
        }
        incident.setPriority(priority);
        incidents.save(incident);
        addUpdate(incident, admin, UpdateType.PRIORITY_CHANGE,
                "Priority changed from " + old.getLabel() + " to " + priority.getLabel() + ".", false);
        notifications.notifyUser(incident.getAssignedOfficer(), incident,
                "Priority of " + incident.getReference() + " is now " + priority.getLabel() + ".");
        return toDetail(incident, admin);
    }

    @Transactional
    public Detail setCategory(UserPrincipal principal, Long id, Long categoryId) {
        User admin = currentUser.load(principal);
        requireAdmin(admin);
        Incident incident = loadVisible(admin, id);
        if (!WorkflowPolicy.canEditTriage(incident.getStatus())) {
            throw ApiException.conflict("Closed incidents cannot be changed.");
        }
        IncidentCategory category = categories.findById(categoryId)
                .filter(IncidentCategory::isActive)
                .orElseThrow(() -> ApiException.badRequest("The selected category is not available."));
        if (incident.getCategory().getId().equals(category.getId())) {
            throw ApiException.badRequest("The incident already has this category.");
        }
        String oldName = incident.getCategory().getName();
        incident.setCategory(category);
        incidents.save(incident);
        addUpdate(incident, admin, UpdateType.CATEGORY_CHANGE,
                "Category changed from " + oldName + " to " + category.getName() + ".", true);
        return toDetail(incident, admin);
    }

    @Transactional
    public Detail addNote(UserPrincipal principal, Long id, NoteRequest req) {
        User actor = currentUser.load(principal);
        Incident incident = loadVisible(actor, id);
        if (!WorkflowPolicy.canAddNote(actor.getRole(), incident.getStatus())) {
            throw ApiException.conflict("Notes cannot be added to this incident in its current status.");
        }
        boolean visible = req.visibleToReporter() != null && req.visibleToReporter();
        addUpdate(incident, actor, UpdateType.NOTE, req.note().trim(), visible);
        if (visible) {
            notifications.notifyUser(incident.getReporter(), incident,
                    "There is a new update on your report " + incident.getReference() + ".");
        }
        if (actor.getRole() == Role.OFFICER) {
            notifications.notifyAdmins(incident, actor.getId(),
                    actor.getFullName() + " added a progress note to " + incident.getReference() + ".");
        } else {
            notifications.notifyUser(incident.getAssignedOfficer(), incident,
                    "The administrator added a note to " + incident.getReference() + ".");
        }
        return toDetail(incident, actor);
    }

    // ------------------------------------------------------------------ helpers

    private Specification<Incident> buildSpec(User user, Filter f) {
        boolean staff = user.getRole() != Role.STUDENT;
        Specification<Incident> spec = IncidentSpecs.scopedTo(user.getRole(), user.getId());
        if (f.status() != null) {
            spec = spec.and(IncidentSpecs.hasStatus(f.status()));
        }
        if (f.priority() != null && staff) {
            spec = spec.and(IncidentSpecs.hasPriority(f.priority()));
        }
        if (f.categoryId() != null) {
            spec = spec.and(IncidentSpecs.hasCategory(f.categoryId()));
        }
        if (user.getRole() == Role.ADMIN) {
            if (f.officerId() != null) {
                spec = spec.and(IncidentSpecs.assignedTo(f.officerId()));
            }
            if (Boolean.TRUE.equals(f.unassigned())) {
                spec = spec.and(IncidentSpecs.unassigned());
            }
        }
        Specification<Incident> keyword = IncidentSpecs.keyword(f.q(), staff);
        if (keyword != null) {
            spec = spec.and(keyword);
        }
        if (f.from() != null) {
            spec = spec.and(IncidentSpecs.createdFrom(f.from()));
        }
        if (f.to() != null) {
            spec = spec.and(IncidentSpecs.createdTo(f.to()));
        }
        return spec;
    }

    private static Sort sortFor(String sort) {
        String key = sort == null ? "newest" : sort;
        return switch (key) {
            case "oldest" -> Sort.by(Sort.Direction.ASC, "createdAt").and(Sort.by(Sort.Direction.ASC, "id"));
            case "updated" -> Sort.by(Sort.Direction.DESC, "updatedAt").and(Sort.by(Sort.Direction.DESC, "id"));
            default -> Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "id"));
        };
    }

    /** Object-level authorization. Hidden records answer 404 so their existence is not revealed. */
    private Incident loadVisible(User viewer, Long id) {
        Incident incident = incidents.findWithDetailsById(id)
                .orElseThrow(() -> ApiException.notFound("Incident not found."));
        boolean allowed = switch (viewer.getRole()) {
            case ADMIN -> true;
            case STUDENT -> incident.getReporter().getId().equals(viewer.getId());
            case OFFICER -> incident.getAssignedOfficer() != null
                    && incident.getAssignedOfficer().getId().equals(viewer.getId());
        };
        if (!allowed) {
            throw ApiException.notFound("Incident not found.");
        }
        return incident;
    }

    private static void requireAdmin(User user) {
        if (user.getRole() != Role.ADMIN) {
            throw ApiException.forbidden("Only administrators can perform this action.");
        }
    }

    private void addUpdate(Incident incident, User actor, UpdateType type, String text, boolean visible) {
        addUpdate(incident, actor, type, text, visible, incident.getStatus());
    }

    private void addUpdate(Incident incident, User actor, UpdateType type, String text, boolean visible,
                           IncidentStatus status) {
        updates.save(new IncidentUpdate(incident, actor, type, status, text, visible));
    }

    private static String clean(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private Detail toDetail(Incident i, User viewer) {
        boolean student = viewer.getRole() == Role.STUDENT;

        List<ImageDto> imageDtos = images.findByIncidentIdOrderByIdAsc(i.getId()).stream()
                .map(im -> new ImageDto(im.getId(), im.getOriginalFileName(), im.getContentType(), im.getSizeBytes(),
                        "/api/incidents/" + i.getId() + "/images/" + im.getId()))
                .toList();

        List<IncidentUpdate> rawUpdates = student
                ? updates.findByIncidentIdAndVisibleToReporterTrueOrderByCreatedAtAscIdAsc(i.getId())
                : updates.findByIncidentIdOrderByCreatedAtAscIdAsc(i.getId());
        List<UpdateDto> updateDtos = rawUpdates.stream().map(u -> toUpdateDto(u, viewer)).toList();

        List<AssignmentDto> assignmentDtos = student ? List.of()
                : assignments.findByIncidentIdOrderByAssignedAtDescIdDesc(i.getId()).stream()
                .map(a -> new AssignmentDto(a.getId(), a.getOfficer().getFullName(), a.getAssignedBy().getFullName(),
                        a.getNote(), a.getAssignedAt()))
                .toList();

        User reporter = i.getReporter();
        User officer = i.getAssignedOfficer();
        return new Detail(
                i.getId(), i.getReference(),
                new CategoryRef(i.getCategory().getId(), i.getCategory().getName()),
                i.getLocation(), i.getIncidentDatetime(), i.getDescription(),
                student ? null : i.getPriority().name(),
                student ? null : i.getPriority().getLabel(),
                i.getStatus().name(), i.getStatus().getLabel(),
                i.getCreatedAt(), i.getUpdatedAt(), i.getClosedAt(),
                student ? null : new Person(reporter.getId(), reporter.getFullName(), reporter.getEmail(), reporter.getPhone()),
                student || officer == null ? null
                        : new Person(officer.getId(), officer.getFullName(), officer.getEmail(), officer.getPhone()),
                officer != null,
                imageDtos, updateDtos, assignmentDtos, actionsFor(viewer, i));
    }

    private UpdateDto toUpdateDto(IncidentUpdate u, User viewer) {
        boolean student = viewer.getRole() == Role.STUDENT;
        String author;
        String authorRole;
        if (student) {
            author = u.getUpdatedBy().getId().equals(viewer.getId()) ? "You" : "UCSIRS Security Team";
            authorRole = "";
        } else {
            author = u.getUpdatedBy().getFullName();
            authorRole = u.getUpdatedBy().getRole().getLabel();
        }
        return new UpdateDto(u.getId(), u.getUpdateType().name(), u.getStatus().name(), u.getStatus().getLabel(),
                u.getUpdateNote(), u.isVisibleToReporter(), author, authorRole, u.getCreatedAt());
    }

    private Actions actionsFor(User viewer, Incident i) {
        IncidentStatus status = i.getStatus();
        Role role = viewer.getRole();
        boolean isAdmin = role == Role.ADMIN;
        boolean ownsAsOfficer = role == Role.OFFICER && i.getAssignedOfficer() != null
                && i.getAssignedOfficer().getId().equals(viewer.getId());

        List<StatusOption> transitions = new ArrayList<>();
        if (isAdmin || ownsAsOfficer) {
            for (IncidentStatus to : WorkflowPolicy.allowedTargets(role, status)) {
                transitions.add(new StatusOption(to.name(), to.getLabel()));
            }
        }
        return new Actions(transitions,
                isAdmin && WorkflowPolicy.canAssign(status),
                (isAdmin || ownsAsOfficer) && WorkflowPolicy.canAddNote(role, status),
                isAdmin && WorkflowPolicy.canEditTriage(status),
                isAdmin && WorkflowPolicy.canEditTriage(status));
    }
}
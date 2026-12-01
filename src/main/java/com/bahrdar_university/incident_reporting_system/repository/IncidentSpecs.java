package com.bahrdar_university.incident_reporting_system.repository;

import com.bahrdar_university.incident_reporting_system.entity.Incident;
import com.bahrdar_university.incident_reporting_system.entity.IncidentStatus;
import com.bahrdar_university.incident_reporting_system.entity.Priority;
import com.bahrdar_university.incident_reporting_system.entity.Role;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class IncidentSpecs {

    private static final Pattern REFERENCE = Pattern.compile("(?i)^(?:inc-?)?0*(\\d{1,12})$");

    private IncidentSpecs() {
    }

    /** Students see their own reports, officers see incidents assigned to them, admins see everything. */
    public static Specification<Incident> scopedTo(Role role, Long userId) {
        return (root, query, cb) -> switch (role) {
            case ADMIN -> cb.conjunction();
            case STUDENT -> cb.equal(root.get("reporter").get("id"), userId);
            case OFFICER -> cb.equal(root.get("assignedOfficer").get("id"), userId);
        };
    }

    public static Specification<Incident> hasStatus(IncidentStatus status) {
        return (root, query, cb) -> cb.equal(root.get("status"), status);
    }

    public static Specification<Incident> hasStatusIn(java.util.Collection<IncidentStatus> statuses) {
        return (root, query, cb) -> root.get("status").in(statuses);
    }

    public static Specification<Incident> hasPriority(Priority priority) {
        return (root, query, cb) -> cb.equal(root.get("priority"), priority);
    }

    public static Specification<Incident> hasCategory(Long categoryId) {
        return (root, query, cb) -> cb.equal(root.get("category").get("id"), categoryId);
    }

    public static Specification<Incident> assignedTo(Long officerId) {
        return (root, query, cb) -> cb.equal(root.get("assignedOfficer").get("id"), officerId);
    }

    public static Specification<Incident> unassigned() {
        return (root, query, cb) -> cb.isNull(root.get("assignedOfficer"));
    }

    public static Specification<Incident> createdFrom(LocalDate from) {
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.<java.time.LocalDateTime>get("createdAt"),
                from.atStartOfDay());
    }

    public static Specification<Incident> createdTo(LocalDate to) {
        return (root, query, cb) -> cb.lessThan(root.<java.time.LocalDateTime>get("createdAt"),
                to.plusDays(1).atStartOfDay());
    }

    /**
     * Free-text search over reference number, location, description and category.
     * Staff may also search by reporter name.
     */
    public static Specification<Incident> keyword(String text, boolean includeReporterName) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String trimmed = text.trim();
        String like = "%" + escapeLike(trimmed.toLowerCase()) + "%";
        Matcher m = REFERENCE.matcher(trimmed);
        Long idMatch = m.matches() ? Long.valueOf(m.group(1)) : null;

        return (root, query, cb) -> {
            List<Predicate> any = new ArrayList<>();
            any.add(cb.like(cb.lower(root.<String>get("location")), like, '\\'));
            any.add(cb.like(cb.lower(root.<String>get("description")), like, '\\'));
            Expression<String> categoryName = root.get("category").<String>get("name");
            any.add(cb.like(cb.lower(categoryName), like, '\\'));
            if (includeReporterName) {
                any.add(cb.like(cb.lower(root.get("reporter").<String>get("fullName")), like, '\\'));
            }
            if (idMatch != null) {
                any.add(cb.equal(root.get("id"), idMatch));
            }
            return cb.or(any.toArray(new Predicate[0]));
        };
    }

    static String escapeLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}

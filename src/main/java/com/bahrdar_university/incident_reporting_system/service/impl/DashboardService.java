package com.bahrdar_university.incident_reporting_system.service.impl;

import com.bahrdar_university.incident_reporting_system.dto.DashboardDtos.*;
import com.bahrdar_university.incident_reporting_system.dto.IncidentDtos.Summary;
import com.bahrdar_university.incident_reporting_system.entity.*;
import com.bahrdar_university.incident_reporting_system.entity.AccountStatus;
import com.bahrdar_university.incident_reporting_system.entity.IncidentStatus;
import com.bahrdar_university.incident_reporting_system.entity.Priority;
import com.bahrdar_university.incident_reporting_system.entity.Role;
import com.bahrdar_university.incident_reporting_system.entity.Incident;
import com.bahrdar_university.incident_reporting_system.repository.*;
import com.bahrdar_university.incident_reporting_system.security.CurrentUser;
import com.bahrdar_university.incident_reporting_system.security.UserPrincipal;
import com.bahrdar_university.incident_reporting_system.service.interfaces.IDashboardService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.criteria.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.*;

/** Real statistics straight from the database, always limited to what the caller may see. */
@Service
public class DashboardService implements IDashboardService {

    @PersistenceContext
    private EntityManager em;

    private final IncidentRepository incidents;
    private final UserRepository users;
    private final NotificationRepository notifications;
    private final IncidentMapper mapper;
    private final CurrentUser currentUser;

    public DashboardService(IncidentRepository incidents, UserRepository users,
                            NotificationRepository notifications, IncidentMapper mapper,
                            CurrentUser currentUser) {
        this.incidents = incidents;
        this.users = users;
        this.notifications = notifications;
        this.mapper = mapper;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public Dashboard build(UserPrincipal principal) {
        User user = currentUser.load(principal);
        Role role = user.getRole();
        Specification<Incident> scope = IncidentSpecs.scopedTo(role, user.getId());

        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (IncidentStatus s : IncidentStatus.values()) {
            byStatus.put(s.name(), 0L);
        }
        for (Object[] row : groupCount(scope, "status")) {
            byStatus.put(((IncidentStatus) row[0]).name(), (Long) row[1]);
        }

        Map<String, Long> byPriority = new LinkedHashMap<>();
        Map<String, Long> byCategory = new LinkedHashMap<>();
        if (role != Role.STUDENT) {
            for (Priority p : Priority.values()) {
                byPriority.put(p.name(), 0L);
            }
            for (Object[] row : groupCount(scope, "priority")) {
                byPriority.put(((Priority) row[0]).name(), (Long) row[1]);
            }
        }
        List<Object[]> categoryRows = groupCount(scope, "category", "name");
        categoryRows.sort((a, b) -> Long.compare((Long) b[1], (Long) a[1]));
        for (Object[] row : categoryRows) {
            byCategory.put((String) row[0], (Long) row[1]);
        }

        long total = byStatus.values().stream().mapToLong(Long::longValue).sum();
        long open = IncidentStatus.OPEN.stream().mapToLong(s -> byStatus.get(s.name())).sum();
        long awaiting = switch (role) {
            case ADMIN -> byStatus.get("SUBMITTED") + byStatus.get("UNDER_REVIEW") + byStatus.get("RESOLVED");
            case OFFICER -> byStatus.get("ASSIGNED") + byStatus.get("IN_PROGRESS");
            case STUDENT -> byStatus.get("SUBMITTED") + byStatus.get("UNDER_REVIEW");
        };
        long criticalOpen = role == Role.STUDENT ? 0
                : incidents.count(scope.and(IncidentSpecs.hasPriority(Priority.CRITICAL))
                .and(IncidentSpecs.hasStatusIn(IncidentStatus.OPEN)));
        long createdToday = incidents.count(scope.and(IncidentSpecs.createdFrom(LocalDate.now())));
        Totals totals = new Totals(total, open, awaiting, byStatus.get("RESOLVED"), byStatus.get("CLOSED"),
                criticalOpen, createdToday);

        List<Summary> recent = incidents.findAll(scope, PageRequest.of(0, 6,
                        Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "id"))))
                .getContent().stream().map(i -> mapper.toSummary(i, role)).toList();

        List<MonthCount> trend = List.of();
        List<OfficerWorkload> workload = List.of();
        Double avgHours = null;
        Long activeUsers = null;
        Long activeOfficers = null;
        if (role == Role.ADMIN) {
            trend = monthlyTrend();
            workload = officerWorkload();
            avgHours = averageResolutionHours();
            activeUsers = users.countByAccountStatus(AccountStatus.ACTIVE);
            activeOfficers = users.countByRoleAndAccountStatus(Role.OFFICER, AccountStatus.ACTIVE);
        }

        return new Dashboard(role.name(), totals, byStatus, byPriority, byCategory, recent, trend, workload,
                avgHours, notifications.countByUserIdAndReadFlagFalse(user.getId()), activeUsers, activeOfficers);
    }

    private List<Object[]> groupCount(Specification<Incident> scope, String... path) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<Object[]> query = cb.createQuery(Object[].class);
        Root<Incident> root = query.from(Incident.class);
        Path<?> p = root;
        for (String segment : path) {
            p = p.get(segment);
        }
        query.multiselect(p, cb.count(root)).groupBy(p);
        Predicate where = scope.toPredicate(root, query, cb);
        if (where != null) {
            query.where(where);
        }
        return new ArrayList<>(em.createQuery(query).getResultList());
    }

    private List<MonthCount> monthlyTrend() {
        YearMonth current = YearMonth.now();
        YearMonth start = current.minusMonths(5);
        Map<YearMonth, Long> counts = new LinkedHashMap<>();
        for (int i = 0; i < 6; i++) {
            counts.put(start.plusMonths(i), 0L);
        }
        for (LocalDateTime created : incidents.findCreatedAtSince(start.atDay(1).atStartOfDay())) {
            counts.merge(YearMonth.from(created), 1L, Long::sum);
        }
        List<MonthCount> result = new ArrayList<>();
        counts.forEach((ym, n) -> result.add(new MonthCount(
                ym.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH) + " " + ym.getYear(), n)));
        return result;
    }

    private List<OfficerWorkload> officerWorkload() {
        Map<Long, long[]> counts = new HashMap<>(); // [active, resolved, closed]
        for (Object[] row : incidents.countByOfficerAndStatus()) {
            Long officerId = (Long) row[0];
            IncidentStatus status = (IncidentStatus) row[1];
            long n = (Long) row[2];
            long[] c = counts.computeIfAbsent(officerId, k -> new long[3]);
            switch (status) {
                case ASSIGNED, IN_PROGRESS -> c[0] += n;
                case RESOLVED -> c[1] += n;
                case CLOSED -> c[2] += n;
                default -> {
                }
            }
        }
        List<OfficerWorkload> result = new ArrayList<>();
        for (User officer : users.findByRoleAndAccountStatusOrderByFullNameAsc(Role.OFFICER, AccountStatus.ACTIVE)) {
            long[] c = counts.getOrDefault(officer.getId(), new long[3]);
            result.add(new OfficerWorkload(officer.getId(), officer.getFullName(), c[0], c[1], c[2]));
        }
        return result;
    }

    private Double averageResolutionHours() {
        List<Object[]> rows = incidents.findClosedDurations();
        if (rows.isEmpty()) {
            return null;
        }
        double totalHours = 0;
        for (Object[] row : rows) {
            totalHours += Duration.between((LocalDateTime) row[0], (LocalDateTime) row[1]).toMinutes() / 60.0;
        }
        return Math.round(totalHours / rows.size() * 10.0) / 10.0;
    }
}

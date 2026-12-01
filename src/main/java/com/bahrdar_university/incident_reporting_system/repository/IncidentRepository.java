package com.bahrdar_university.incident_reporting_system.repository;

import com.bahrdar_university.incident_reporting_system.entity.Incident;
import com.bahrdar_university.incident_reporting_system.entity.IncidentStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface IncidentRepository extends JpaRepository<Incident, Long>, JpaSpecificationExecutor<Incident> {
    @Override
    @EntityGraph(attributePaths = {"category", "reporter", "assignedOfficer"})
    Page<Incident> findAll(Specification<Incident> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"category", "reporter", "assignedOfficer"})
    List<Incident> findAll(Specification<Incident> spec, org.springframework.data.domain.Sort sort);

    @Query("select i from Incident i join fetch i.category join fetch i.reporter left join fetch i.assignedOfficer where i.id = :id")
    java.util.Optional<Incident> findWithDetailsById(@Param("id") Long id);

    long countByCategoryId(Long categoryId);

    long countByAssignedOfficerIdAndStatusIn(Long officerId, Collection<IncidentStatus> statuses);

    @Query("select i.createdAt from Incident i where i.createdAt >= :since")
    List<LocalDateTime> findCreatedAtSince(@Param("since") LocalDateTime since);

    @Query("select i.createdAt, i.closedAt from Incident i where i.closedAt is not null")
    List<Object[]> findClosedDurations();

    @Query("select i.assignedOfficer.id, i.status, count(i) from Incident i "
            + "where i.assignedOfficer is not null group by i.assignedOfficer.id, i.status")
    List<Object[]> countByOfficerAndStatus();
}

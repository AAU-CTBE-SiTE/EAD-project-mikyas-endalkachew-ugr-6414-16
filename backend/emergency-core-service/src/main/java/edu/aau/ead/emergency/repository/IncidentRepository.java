package edu.aau.ead.emergency.repository;

import edu.aau.ead.emergency.entity.Incident;
import edu.aau.ead.emergency.entity.IncidentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.UUID;

public interface IncidentRepository extends JpaRepository<Incident, UUID>, JpaSpecificationExecutor<Incident> {
    Page<Incident> findByReporterId(UUID reporterId, Pageable pageable);
    long countByStatus(IncidentStatus status);
}
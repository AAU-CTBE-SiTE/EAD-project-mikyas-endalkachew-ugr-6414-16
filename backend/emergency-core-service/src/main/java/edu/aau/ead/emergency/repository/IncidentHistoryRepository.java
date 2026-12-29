package edu.aau.ead.emergency.repository;

import edu.aau.ead.emergency.entity.IncidentHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface IncidentHistoryRepository extends JpaRepository<IncidentHistory, UUID> {
    List<IncidentHistory> findByIncidentIdOrderByCreatedAtAsc(UUID incidentId);
}
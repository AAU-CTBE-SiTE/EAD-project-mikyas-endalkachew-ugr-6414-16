package edu.aau.ead.emergency.repository;

import edu.aau.ead.emergency.entity.Assignment;
import edu.aau.ead.emergency.entity.AssignmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface AssignmentRepository extends JpaRepository<Assignment, UUID> {
    boolean existsByTeamIdAndStatusIn(UUID teamId, Collection<AssignmentStatus> statuses);
    List<Assignment> findByIncidentIdOrderByAssignedAtDesc(UUID incidentId);
    List<Assignment> findByTeamResponderUserIdOrderByAssignedAtDesc(UUID responderUserId);
}
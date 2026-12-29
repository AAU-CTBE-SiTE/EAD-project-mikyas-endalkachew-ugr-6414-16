package edu.aau.ead.emergency.repository;

import edu.aau.ead.emergency.entity.AssignmentHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AssignmentHistoryRepository extends JpaRepository<AssignmentHistory, UUID> {
    List<AssignmentHistory> findByAssignmentIdOrderByCreatedAtAsc(UUID assignmentId);
}
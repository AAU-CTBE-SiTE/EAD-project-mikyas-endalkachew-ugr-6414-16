package edu.aau.ead.emergency.repository;

import edu.aau.ead.emergency.entity.ResponseTeam;
import edu.aau.ead.emergency.entity.TeamAvailability;
import edu.aau.ead.emergency.entity.TeamType;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ResponseTeamRepository extends JpaRepository<ResponseTeam, UUID> {

    List<ResponseTeam> findByActiveTrueAndAvailability(TeamAvailability availability);

    List<ResponseTeam> findByActiveTrueAndAvailabilityAndTeamType(TeamAvailability availability, TeamType teamType);

    boolean existsByName(String name);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM ResponseTeam t WHERE t.id = :id")
    Optional<ResponseTeam> findByIdForUpdate(@Param("id") UUID id);
}
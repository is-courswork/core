package ru.itmo.airlines.core.dao.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.itmo.airlines.core.dao.entity.FlightEntity;

import java.util.Optional;
import java.util.UUID;

public interface FlightRepository extends JpaRepository<FlightEntity, UUID> {

    boolean existsByRun_Id(UUID runId);

    Optional<FlightEntity> findByRun_Id(UUID runId);

    @Query("select f.run.id from FlightEntity f where f.id = :id")
    Optional<UUID> findRunIdById(@Param("id") UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select f from FlightEntity f where f.id = :id")
    Optional<FlightEntity> findByIdForUpdate(@Param("id") UUID id);
}

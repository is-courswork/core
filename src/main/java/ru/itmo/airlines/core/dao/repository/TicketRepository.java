package ru.itmo.airlines.core.dao.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.itmo.airlines.core.api.model.CabinClass;
import ru.itmo.airlines.core.api.model.TicketStatus;
import ru.itmo.airlines.core.dao.entity.TicketEntity;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TicketRepository extends JpaRepository<TicketEntity, UUID>, JpaSpecificationExecutor<TicketEntity> {

    boolean existsByPassenger_Id(UUID passengerId);

    boolean existsBySeat_Id(UUID seatId);

    long countByFlight_IdAndCabinClassAndStatusNot(UUID flightId, CabinClass cabinClass, TicketStatus status);

    List<TicketEntity> findByFlight_Id(UUID flightId);

    List<TicketEntity> findByFlight_IdAndStatus(UUID flightId, TicketStatus status);

    @Query("select t.flight.id from TicketEntity t where t.id = :id")
    Optional<UUID> findFlightIdById(@Param("id") UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from TicketEntity t where t.id = :id")
    Optional<TicketEntity> findByIdForUpdate(@Param("id") UUID id);
}

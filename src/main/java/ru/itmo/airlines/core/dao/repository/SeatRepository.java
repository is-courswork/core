package ru.itmo.airlines.core.dao.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.itmo.airlines.core.api.model.CabinClass;
import ru.itmo.airlines.core.dao.entity.SeatEntity;

import java.util.List;
import java.util.UUID;

public interface SeatRepository extends JpaRepository<SeatEntity, UUID> {

    List<SeatEntity> findByFlight_Id(UUID flightId);

    List<SeatEntity> findByFlight_IdAndCabinClass(UUID flightId, CabinClass cabinClass);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select s from SeatEntity s
        where s.flight.id = :flightId
          and s.cabinClass = :cabinClass
          and not exists (
              select t.id from TicketEntity t where t.seat = s
          )
        order by s.seatNumber, s.id
        """)
    List<SeatEntity> findFreeSeatsForUpdate(@Param("flightId") UUID flightId,
                                            @Param("cabinClass") CabinClass cabinClass,
                                            Pageable pageable);
}

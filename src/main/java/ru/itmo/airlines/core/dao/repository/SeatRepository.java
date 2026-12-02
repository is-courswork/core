package ru.itmo.airlines.core.dao.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.itmo.airlines.core.dao.entity.SeatEntity;
import ru.itmo.airlines.core.api.model.CabinClass;
import java.util.List;
import java.util.UUID;

public interface SeatRepository extends JpaRepository<SeatEntity, UUID> {

    List<SeatEntity> findByFlight_Id(UUID flightId);

    List<SeatEntity> findByFlight_IdAndCabinClass(UUID flightId, CabinClass cabinClass);
}

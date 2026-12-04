package ru.itmo.airlines.core.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import ru.itmo.airlines.core.api.model.TicketResponse;
import ru.itmo.airlines.core.dao.entity.TicketEntity;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Mapper
public interface TicketMapper {

    @Mapping(target = "flightId", source = "flight.id")
    @Mapping(target = "passengerId", source = "passenger.id")
    @Mapping(target = "seatId", source = "seat.id")
    @Mapping(target = "seatNumber", source = "seat.seatNumber")
    TicketResponse toResponse(TicketEntity entity);

    default OffsetDateTime map(Instant value) {
        return value == null ? null : value.atOffset(ZoneOffset.UTC);
    }
}

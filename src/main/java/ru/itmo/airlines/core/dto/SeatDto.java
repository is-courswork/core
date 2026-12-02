package ru.itmo.airlines.core.dto;

import ru.itmo.airlines.core.api.model.CabinClass;
import java.util.UUID;

public record SeatDto(
    UUID id,
    UUID flightId,
    String seatNumber,
    CabinClass cabinClass
) {
}

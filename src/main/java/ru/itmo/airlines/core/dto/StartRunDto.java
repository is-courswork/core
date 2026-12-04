package ru.itmo.airlines.core.dto;

import java.util.UUID;

public record StartRunDto(
    UUID flightId,
    UUID airlineAccountId
) {
}

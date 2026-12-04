package ru.itmo.airlines.core.dto;

import java.util.UUID;

public record CreatePassengerDto(
    UUID runId,
    String fullName
) {
}

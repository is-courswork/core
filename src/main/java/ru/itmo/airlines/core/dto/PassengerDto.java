package ru.itmo.airlines.core.dto;

import java.util.UUID;

public record PassengerDto(
    UUID id,
    UUID runId,
    String fullName,
    UUID accountId
) {
}

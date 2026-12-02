package ru.itmo.airlines.core.dto;

import ru.itmo.airlines.core.api.model.*;

import java.util.UUID;

public record RunSettingsDto(
    UUID runId,
    SimulationSettings simulation,
    TimingSettings timing,
    FlightSettings flight,
    PricingSettings pricing,
    OverbookingSettings overbooking,
    CostsSettings costs
) {
}

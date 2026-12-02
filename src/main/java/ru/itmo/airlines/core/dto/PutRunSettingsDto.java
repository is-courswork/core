package ru.itmo.airlines.core.dto;

import ru.itmo.airlines.core.api.model.*;

public record PutRunSettingsDto(
    SimulationSettings simulation,
    TimingSettings timing,
    FlightSettings flight,
    PricingSettings pricing,
    OverbookingSettings overbooking,
    CostsSettings costs
) {
}

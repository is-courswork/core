package ru.itmo.airlines.core.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RestController;
import ru.itmo.airlines.core.api.FlightApi;
import ru.itmo.airlines.core.api.model.*;
import ru.itmo.airlines.core.mapper.FlightMapper;
import ru.itmo.airlines.core.mapper.SeatMapper;
import ru.itmo.airlines.core.service.FlightService;
import ru.itmo.airlines.core.service.TicketService;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class FlightController implements FlightApi {

    private final FlightService flightService;
    private final FlightMapper flightMapper;
    private final SeatMapper seatMapper;
    private final TicketService ticketService;

    @Override
    public FlightResponse createFlight(CreateFlightRequest request) {
        return flightMapper.toResponse(flightService.createFlight(flightMapper.toDto(request)));
    }

    @Override
    public FlightResponse getFlight(UUID flightId) {
        return flightMapper.toResponse(flightService.getFlight(flightId));
    }

    @Override
    public List<SeatResponse> listFlightSeats(UUID flightId, CabinClass cabinClass) {
        return flightService.listFlightSeats(flightId, cabinClass).stream().map(seatMapper::toResponse).toList();
    }

    @Override
    public List<TicketResponse> listFlightTickets(UUID flightId, CabinClass cabinClass, TicketStatus status) {
        return ticketService.list(flightId, cabinClass, status);
    }

    @Override
    public void closeFlightCheckIn(UUID flightId) {
        ticketService.closeCheckIn(flightId);
    }

    @Override
    public FlightPurchaseResponse purchaseFlightTicket(UUID flightId, String idempotencyKey, FlightPurchaseRequest request) {
        return ticketService.purchaseWithPassenger(flightId, idempotencyKey, request);
    }
}

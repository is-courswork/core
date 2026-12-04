package ru.itmo.airlines.core.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RestController;
import ru.itmo.airlines.core.api.TicketApi;
import ru.itmo.airlines.core.api.model.CheckInResponse;
import ru.itmo.airlines.core.api.model.PurchaseTicketRequest;
import ru.itmo.airlines.core.api.model.TicketResponse;
import ru.itmo.airlines.core.service.TicketService;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class TicketController implements TicketApi {

    private final TicketService ticketService;

    @Override
    public TicketResponse purchaseTicket(PurchaseTicketRequest request) {
        return ticketService.purchase(request);
    }

    @Override
    public TicketResponse getTicket(UUID ticketId) {
        return ticketService.get(ticketId);
    }

    @Override
    public void refundTicket(UUID ticketId) {
        ticketService.refund(ticketId);
    }

    @Override
    public CheckInResponse checkInTicket(UUID ticketId) {
        return ticketService.checkIn(ticketId);
    }
}

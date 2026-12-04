package ru.itmo.airlines.core.controller;

import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RestController;

import ru.itmo.airlines.core.api.PassengerApi;
import ru.itmo.airlines.core.api.model.CreatePassengerRequest;
import ru.itmo.airlines.core.api.model.PassengerResponse;
import ru.itmo.airlines.core.exception.OperationNotImplementedException;
import ru.itmo.airlines.core.mapper.PassengerMapper;
import ru.itmo.airlines.core.service.PassengerService;

@RestController
@RequiredArgsConstructor
public class PassengerController implements PassengerApi {

    private final PassengerService passengerService;
    private final PassengerMapper passengerMapper;

    @Override
    public PassengerResponse createPassenger(CreatePassengerRequest request) {
        return passengerMapper.toResponse(
            passengerService.create(passengerMapper.toDto(request))
        );
    }

    @Override
    public PassengerResponse getPassenger(UUID passengerId) {
        return passengerMapper.toResponse(
            passengerService.get(passengerId)
        );
    }
}

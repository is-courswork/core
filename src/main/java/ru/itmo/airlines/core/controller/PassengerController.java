package ru.itmo.airlines.core.controller;

import java.util.UUID;

import org.springframework.web.bind.annotation.RestController;

import ru.itmo.airlines.core.api.PassengerApi;
import ru.itmo.airlines.core.api.model.CreatePassengerRequest;
import ru.itmo.airlines.core.api.model.PassengerResponse;
import ru.itmo.airlines.core.exception.OperationNotImplementedException;

@RestController
public class PassengerController implements PassengerApi {

    @Override
    public PassengerResponse createPassenger(CreatePassengerRequest request) {
        // TODO: Для существующего runId создать пассажира и его уникальный счёт PASSENGER с нулевым балансом
        // в одной транзакции. Проверить имя и допустимую длину согласно согласованной схеме; выровнять
        // старый лимит DTO и ограничение БД до реализации. Вернуть 201 с id, runId, fullName и accountId.
        // Для несуществующего Run — 404. При ошибке не оставлять счёт без пассажира.
        // Исполнитель создаёт пассажира только в рамках успешной составной покупки.
        throw new OperationNotImplementedException("createPassenger");
    }

    @Override
    public PassengerResponse getPassenger(UUID passengerId) {
        // TODO: Прочитать Passenger из Core по ID, вернуть 200 с id, runId, fullName и связанным accountId.
        // Не создавать счёт при чтении. При неизвестном ID вернуть 404.
        throw new OperationNotImplementedException("getPassenger");
    }
}

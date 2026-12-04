package ru.itmo.airlines.core.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RestController;
import ru.itmo.airlines.core.api.FlightApi;
import ru.itmo.airlines.core.api.model.*;
import ru.itmo.airlines.core.exception.OperationNotImplementedException;
import ru.itmo.airlines.core.mapper.FlightMapper;
import ru.itmo.airlines.core.mapper.SeatMapper;
import ru.itmo.airlines.core.service.FlightService;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class FlightController implements FlightApi {

    private final FlightService flightService;
    private final FlightMapper flightMapper;
    private final SeatMapper seatMapper;

    @Override
    public FlightResponse createFlight(CreateFlightRequest request) {
        return flightMapper.toResponse(flightService.createFlight(flightMapper.toDto(request)));
    }

    @Override
    public FlightResponse getFlight(UUID flightId) {
        return flightMapper.toResponse(flightService.getFlight(flightId));
    }

    @Override
    public List<SeatResponse> listFlightSeats(
        UUID flightId,
        CabinClass cabinClass
    ) {
        return flightService.listFlightSeats(flightId, cabinClass)
            .stream()
            .map(seatMapper::toResponse)
            .toList();
    }

    @Override
    public List<TicketResponse> listFlightTickets(UUID flightId, CabinClass cabinClass, TicketStatus status) {
        // TODO: проверить существование рейса (404), выбрать только его билеты. Если заданы cabinClass
        // и status, применить оба фильтра. Вернуть TicketResponse с ценой, purchasedAt и назначенным
        // местом, если оно имеется. 200 с пустым массивом означает существующий рейс без совпадений.
        throw new OperationNotImplementedException("listFlightTickets");
    }

    @Override
    public void closeFlightCheckIn(UUID flightId) {
        // TODO: проверить рейс и допустимость операции. Под блокировкой, общей с регистрацией
        // и возвратом, за одну транзакцию перевести PURCHASED только этого рейса в NO_SHOW.
        // Остальные статусы, места и деньги сохранить. Запомнить закрытие для идемпотентного
        // повтора (204 даже при нуле неявок). Неизвестный рейс — 404, несовместимая операция — 409.
        // Момент закрытия определяет симулятор. Ответ пустой, аналитика считается отдельно.
        throw new OperationNotImplementedException("closeFlightCheckIn");
    }

    @Override
    public FlightPurchaseResponse purchaseFlightTicket(UUID flightId, String idempotencyKey, FlightPurchaseRequest request) {
        // TODO: В транзакции заблокировать рейс и проверить сохранённую покупку по ключу. Тот же ключ
        // с теми же параметрами возвращает исходный ticketId без повторного списания, другое тело — 409.
        // Проверить RUNNING, класс, имя и цену, посчитать действующие продажи с учётом добровольных
        // возвратов. Лимит класса — число физических кресел плюс extra_seats при включённом овербукинге.
        // Проверку последней квоты и запись сериализовать. Создать Passenger и его Account (PASSENGER),
        // билет PURCHASED с seatId=null, договорённой ценой и виртуальным purchasedAt. Перевести цену
        // между счетами пассажира и авиакомпании и сохранить результат для повторов той же транзакцией.
        // Вернуть 201 с ticketId. Ошибка откатывает все записи. 404 для неизвестного рейса, 400 для
        // неверных полей, 409 при исчерпанной квоте или конфликте состояния. Цены и дедлайны не моделировать.
        throw new OperationNotImplementedException("purchaseFlightTicket");
    }
}

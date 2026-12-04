package ru.itmo.airlines.core.controller;

import java.util.UUID;

import org.springframework.web.bind.annotation.RestController;

import ru.itmo.airlines.core.api.TicketApi;
import ru.itmo.airlines.core.api.model.CheckInResponse;
import ru.itmo.airlines.core.api.model.PurchaseTicketRequest;
import ru.itmo.airlines.core.api.model.TicketResponse;
import ru.itmo.airlines.core.exception.OperationNotImplementedException;

@RestController
public class TicketController implements TicketApi {

    @Override
    public TicketResponse purchaseTicket(PurchaseTicketRequest request) {
        // TODO: Существующая покупка для готового passengerId. Проверить рейс, пассажира и счета одного прогона,
        // доступность класса, лимит мест с овербукингом и отсутствие другого билета пассажира.
        // Заблокировать записи для конкурентной продажи. Атомарно создать PURCHASED с seatId=null, сохранить
        // цену и purchasedAt из запроса и перевести цену со счёта пассажира на счёт авиакомпании.
        // 201 с TicketResponse, 404 для неизвестных ссылок, 400 для некорректных данных, 409 при конфликте.
        // Составную покупку симулятора реализовать отдельно с общими правилами продажи.
        throw new OperationNotImplementedException("purchaseTicket");
    }

    @Override
    public TicketResponse getTicket(UUID ticketId) {
        // TODO: Прочитать билет и номер назначенного кресла, если оно есть, в read-only операции.
        // Вернуть TicketResponse с сохранёнными ценой, классом, purchasedAt и статусом (200).
        // Неназначенное место оставить пустым. Для неизвестного ticketId вернуть 404.
        throw new OperationNotImplementedException("getTicket");
    }

    @Override
    public void refundTicket(UUID ticketId) {
        // TODO: Под блокировкой билета найти его счета (404 для неизвестного билета). Для REFUNDED повторно вернуть 204.
        // Для PURCHASED в одной транзакции вернуть Ticket.price с авиакомпании пассажиру и сохранить REFUNDED.
        // Терминальный статус другого вида — 409. Двойной возврат, в том числе при конкурентных вызовах, исключить.
        // Ответ пустой. Виртуальный дедлайн проверяет симулятор при постановке события.
        throw new OperationNotImplementedException("refundTicket");
    }

    @Override
    public CheckInResponse checkInTicket(UUID ticketId) {
        // TODO: Заблокировать билет. Для CHECKED_IN вернуть тот же seatId; для DENIED_BOARDING — прежний отказ.
        // Для PURCHASED найти и заблокировать свободное кресло его рейса и класса в стабильном порядке номеров.
        // Если кресло есть, атомарно назначить seatId и CHECKED_IN. Иначе извлечь compensation из зафиксированных
        // RunSettings.overbooking по классу билета, вернуть уплаченную цену и выплатить компенсацию пассажиру,
        // зафиксировать DENIED_BOARDING без места. Финансы и статус изменяются в одной транзакции.
        // Оба исхода — 200. Неизвестный билет — 404, REFUNDED/NO_SHOW — 409. Не пересаживать в другой класс.
        // Время и размер выплаты клиент не передаёт; потеря ответа не должна приводить ко второй выплате.
        throw new OperationNotImplementedException("checkInTicket");
    }
}

package ru.itmo.airlines.core.service;

import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.itmo.airlines.core.api.model.*;
import ru.itmo.airlines.core.dao.entity.*;
import ru.itmo.airlines.core.dao.repository.*;
import ru.itmo.airlines.core.dto.CreatePassengerDto;
import ru.itmo.airlines.core.exception.BadRequestException;
import ru.itmo.airlines.core.exception.ConflictException;
import ru.itmo.airlines.core.exception.NotFoundException;
import ru.itmo.airlines.core.mapper.TicketMapper;
import ru.itmo.airlines.core.model.AccountOwnerType;
import ru.itmo.airlines.core.model.RunStatus;
import ru.itmo.airlines.core.util.TimeProvider;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TicketService {

    private static final BigDecimal MONEY_LIMIT = new BigDecimal("1000000000000");

    private final TicketRepository ticketRepository;
    private final FlightRepository flightRepository;
    private final RunRepository runRepository;
    private final PassengerRepository passengerRepository;
    private final AccountRepository accountRepository;
    private final SeatRepository seatRepository;
    private final RunSettingsRepository settingsRepository;
    private final RunCommandRepository commandRepository;
    private final PassengerService passengerService;
    private final TicketMapper ticketMapper;
    private final TimeProvider timeProvider;

    @Transactional(readOnly = true)
    public TicketResponse get(UUID ticketId) {
        TicketEntity ticket = ticketRepository.findById(ticketId)
            .orElseThrow(() -> NotFoundException.of("Билет", ticketId));
        return ticketMapper.toResponse(ticket);
    }

    @Transactional(readOnly = true)
    public List<TicketResponse> list(UUID flightId, CabinClass cabinClass, TicketStatus status) {
        if (!flightRepository.existsById(flightId)) {
            throw NotFoundException.of("Рейс", flightId);
        }

        return ticketRepository.findAll((root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("flight").get("id"), flightId));

            if (cabinClass != null) {
                predicates.add(cb.equal(root.get("cabinClass"), cabinClass));
            }

            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }

            return cb.and(predicates.toArray(Predicate[]::new));
        }, Sort.by("purchasedAt", "id")).stream().map(ticketMapper::toResponse).toList();
    }

    @Transactional
    public TicketResponse purchase(PurchaseTicketRequest request) {
        validatePurchase(request.getCabinClass(), request.getPrice(), request.getPurchasedAt());
        if (request.getFlightId() == null || request.getPassengerId() == null) {
            throw new BadRequestException("Необходимо указать рейс и пассажира");
        }
        FlightEntity flight = lockFlight(request.getFlightId());
        PassengerEntity passenger = passengerRepository.findById(request.getPassengerId())
            .orElseThrow(() -> NotFoundException.of("Пассажир", request.getPassengerId()));
        TicketEntity ticket = createTicket(flight, passenger, request.getCabinClass(), request.getPrice(), request.getPurchasedAt());
        return ticketMapper.toResponse(ticket);
    }

    @Transactional
    public FlightPurchaseResponse purchaseWithPassenger(UUID flightId, String idempotencyKey, FlightPurchaseRequest request) {
        if (idempotencyKey == null || idempotencyKey.isEmpty()) {
            throw new BadRequestException("Необходимо передать заголовок Idempotency-Key");
        }

        validatePurchase(request.getCabinClass(), request.getPrice(), request.getPurchasedAt());

        if (request.getFullName() == null || request.getFullName().isBlank() || request.getFullName().length() > 160) {
            throw new BadRequestException("Имя пассажира должно содержать от 1 до 160 символов " + "и не состоять только из пробелов");
        }

        FlightEntity flight = lockFlight(flightId);
        RunEntity run = flight.getRun();

        var previous = commandRepository.findByRun_IdAndIdempotencyKey(run.getId(), idempotencyKey);

        if (previous.isPresent()) {
            RunCommandEntity command = previous.get();

            if (!"PURCHASE".equals(command.getCommandType()) || !samePurchase(command.getPurchaseRequest(), request)) {
                throw new ConflictException("Этот Idempotency-Key уже использован " + "для другой команды или с другими параметрами");
            }

            return new FlightPurchaseResponse(command.getTicketId());
        }

        requireOpen(flight);

        var passengerDto = passengerService.create(new CreatePassengerDto(run.getId(), request.getFullName()));

        PassengerEntity passenger = passengerRepository.findById(passengerDto.id()).orElseThrow(() -> new IllegalStateException("Созданный пассажир не найден"));

        TicketEntity ticket = createTicket(flight, passenger, request.getCabinClass(), request.getPrice(), request.getPurchasedAt());

        RunCommandEntity command = new RunCommandEntity();
        command.setRun(run);
        command.setCommandType("PURCHASE");
        command.setIdempotencyKey(idempotencyKey);
        command.setPurchaseRequest(request);
        command.setTicketId(ticket.getId());
        command.setCreatedAt(timeProvider.now());

        commandRepository.save(command);

        return new FlightPurchaseResponse(ticket.getId());
    }

    @Transactional
    public void refund(UUID ticketId) {
        TicketEntity ticket = lockTicket(ticketId);

        if (ticket.getStatus() == TicketStatus.REFUNDED) {
            return;
        }

        if (ticket.getStatus() != TicketStatus.PURCHASED) {
            throw new ConflictException("Вернуть можно только купленный билет без регистрации");
        }

        requireOpen(ticket.getFlight());

        transfer(ticket.getPassenger(), ticket.getRun(), ticket.getPrice(), false);

        ticket.setStatus(TicketStatus.REFUNDED);
    }

    @Transactional
    public CheckInResponse checkIn(UUID ticketId) {
        TicketEntity ticket = lockTicket(ticketId);

        if (ticket.getStatus() == TicketStatus.CHECKED_IN || ticket.getStatus() == TicketStatus.DENIED_BOARDING) {
            return checkInResponse(ticket);
        }

        if (ticket.getStatus() != TicketStatus.PURCHASED) {
            throw new ConflictException("Регистрация недоступна для текущего статуса билета");
        }

        requireOpen(ticket.getFlight());

        var seats = seatRepository.findFreeSeatsForUpdate(ticket.getFlight().getId(), ticket.getCabinClass(), PageRequest.of(0, 1));

        if (!seats.isEmpty()) {
            ticket.setSeat(seats.getFirst());
            ticket.setStatus(TicketStatus.CHECKED_IN);
        } else {
            var settings = settings(ticket.getRun().getId());
            var overbooking = overbooking(settings, ticket.getCabinClass());

            BigDecimal compensation = BigDecimal.ZERO;

            if (overbooking != null && Boolean.TRUE.equals(overbooking.getEnabled())) {
                compensation = money(overbooking.getCompensation());
            }

            transfer(ticket.getPassenger(), ticket.getRun(), ticket.getPrice().add(compensation), false);

            ticket.setStatus(TicketStatus.DENIED_BOARDING);
        }

        return checkInResponse(ticket);
    }

    @Transactional
    public void closeCheckIn(UUID flightId) {
        FlightEntity flight = lockFlight(flightId);

        if (flight.isCheckInClosed()) {
            return;
        }

        requireRunning(flight.getRun());

        for (TicketEntity ticket : ticketRepository.findByFlight_IdAndStatus(flightId, TicketStatus.PURCHASED)) {
            ticket.setStatus(TicketStatus.NO_SHOW);
        }

        flight.setCheckInClosed(true);
    }

    private TicketEntity createTicket(FlightEntity flight, PassengerEntity passenger, CabinClass cabinClass, BigDecimal price, OffsetDateTime purchasedAt) {
        requireOpen(flight);

        if (!passenger.getRun().getId().equals(flight.getRun().getId())) {
            throw new ConflictException("Пассажир и рейс должны относиться к одному прогону");
        }

        if (ticketRepository.existsByPassenger_Id(passenger.getId())) {
            throw new ConflictException("У пассажира уже есть билет");
        }

        int capacity = cabinClass == CabinClass.ECONOMY ? flight.getEconomySeats() : flight.getBusinessSeats();

        if (capacity == 0) {
            throw new ConflictException("В рейсе отсутствует выбранный класс");
        }

        var settings = settings(flight.getRun().getId());
        var overbooking = overbooking(settings, cabinClass);

        long limit = capacity;

        if (overbooking != null && Boolean.TRUE.equals(overbooking.getEnabled())) {
            limit += overbooking.getExtraSeats();
        }

        long sold = ticketRepository.countByFlight_IdAndCabinClassAndStatusNot(flight.getId(), cabinClass, TicketStatus.REFUNDED);

        if (sold >= limit) {
            throw new ConflictException("Лимит продажи билетов выбранного класса исчерпан");
        }

        BigDecimal normalizedPrice = money(price);

        transfer(passenger, flight.getRun(), normalizedPrice, true);

        TicketEntity ticket = new TicketEntity();
        ticket.setRun(flight.getRun());
        ticket.setFlight(flight);
        ticket.setPassenger(passenger);
        ticket.setCabinClass(cabinClass);
        ticket.setPrice(normalizedPrice);
        ticket.setStatus(TicketStatus.PURCHASED);
        ticket.setPurchasedAt(purchasedAt.toInstant());

        return ticketRepository.save(ticket);
    }

    private FlightEntity lockFlight(UUID flightId) {
        UUID runId = flightRepository.findRunIdById(flightId)
            .orElseThrow(() -> NotFoundException.of("Рейс", flightId));
        runRepository.findByIdForUpdate(runId)
            .orElseThrow(() -> NotFoundException.of("Прогон", runId));
        return flightRepository.findByIdForUpdate(flightId)
            .orElseThrow(() -> NotFoundException.of("Рейс", flightId));
    }

    private TicketEntity lockTicket(UUID ticketId) {
        UUID flightId = ticketRepository.findFlightIdById(ticketId)
            .orElseThrow(() -> NotFoundException.of("Билет", ticketId));
        lockFlight(flightId);
        return ticketRepository.findByIdForUpdate(ticketId)
            .orElseThrow(() -> NotFoundException.of("Билет", ticketId));
    }

    private void requireRunning(RunEntity run) {
        if (run.getStatus() != RunStatus.RUNNING) {
            throw new ConflictException("Операция доступна только для работающего прогона");
        }
    }

    private void requireOpen(FlightEntity flight) {
        requireRunning(flight.getRun());
        if (flight.isCheckInClosed()) {
            throw new ConflictException("Регистрация на рейс уже закрыта");
        }
    }

    private RunSettingsEntity settings(UUID runId) {
        return settingsRepository.findById(runId).orElseThrow(() -> new ConflictException("У прогона отсутствуют настройки"));
    }

    private CabinOverbookingSettings overbooking(RunSettingsEntity settings, CabinClass cabinClass) {
        return cabinClass == CabinClass.ECONOMY ? settings.getOverbooking().getECONOMY() : settings.getOverbooking().getBUSINESS();
    }

    private void transfer(PassengerEntity passenger, RunEntity run, BigDecimal amount, boolean toAirline) {
        AccountEntity passengerAccount = accountRepository.findByIdForUpdate(passenger.getAccount().getId())
            .orElseThrow(() -> new IllegalStateException("У пассажира отсутствует счёт"));
        AccountEntity airline = accountRepository.findByRun_IdAndOwnerType(run.getId(), AccountOwnerType.AIRLINE)
            .orElseThrow(() -> new IllegalStateException("У прогона отсутствует счёт авиакомпании"));
        airline = accountRepository.findByIdForUpdate(airline.getId()).orElseThrow(() -> new IllegalStateException("Счёт авиакомпании не найден"));
        if (!passengerAccount.getRun().getId().equals(run.getId()) || passengerAccount.getOwnerType() != AccountOwnerType.PASSENGER) {
            throw new ConflictException("Счёт пассажира не соответствует прогону");
        }
        BigDecimal delta = toAirline ? amount : amount.negate();
        BigDecimal passengerBalance = passengerAccount.getBalance().subtract(delta);
        BigDecimal airlineBalance = airline.getBalance().add(delta);
        if (passengerBalance.abs().compareTo(MONEY_LIMIT) >= 0 || airlineBalance.abs().compareTo(MONEY_LIMIT) >= 0) {
            throw new ConflictException("Превышен допустимый размер баланса");
        }
        passengerAccount.setBalance(passengerBalance);
        airline.setBalance(airlineBalance);
    }

    private void validatePurchase(CabinClass cabinClass, BigDecimal price, OffsetDateTime purchasedAt) {
        if (cabinClass == null || purchasedAt == null) {
            throw new BadRequestException("Необходимо указать класс и время покупки");
        }
        money(price);
    }

    private BigDecimal money(BigDecimal value) {
        if (value == null || value.signum() < 0 || value.compareTo(MONEY_LIMIT) >= 0) {
            throw new BadRequestException("Денежная сумма должна быть неотрицательной " + "и меньше 1000000000000");
        }
        try {
            return value.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException exception) {
            throw new BadRequestException("Денежная сумма не должна содержать доли копейки");
        }
    }

    private boolean samePurchase(FlightPurchaseRequest previous, FlightPurchaseRequest current) {
        return previous != null && previous.getFullName().equals(current.getFullName()) && previous.getCabinClass() == current.getCabinClass() && previous.getPrice().compareTo(current.getPrice()) == 0 && previous.getPurchasedAt().toInstant().equals(current.getPurchasedAt().toInstant());
    }

    private CheckInResponse checkInResponse(TicketEntity ticket) {
        CheckInResponse response = new CheckInResponse();
        if (ticket.getStatus() == TicketStatus.CHECKED_IN) {
            response.setStatus(CheckInStatus.CHECKED_IN);
            response.setSeatId(ticket.getSeat().getId());
        } else {
            response.setStatus(CheckInStatus.DENIED_BOARDING);
        }
        return response;
    }
}

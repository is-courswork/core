package ru.itmo.airlines.core.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import ru.itmo.airlines.core.api.model.CabinClass;
import ru.itmo.airlines.core.api.model.ReportSeat;
import ru.itmo.airlines.core.api.model.ReportMetrics;
import ru.itmo.airlines.core.api.model.ReportSummary;
import ru.itmo.airlines.core.api.model.RunAnalytics;
import ru.itmo.airlines.core.api.model.RunReportResponse;
import ru.itmo.airlines.core.api.model.TicketStatus;
import ru.itmo.airlines.core.dao.entity.RunEntity;
import ru.itmo.airlines.core.dao.entity.RunReportEntity;
import ru.itmo.airlines.core.dao.entity.RunSettingsEntity;
import ru.itmo.airlines.core.dao.entity.TicketEntity;
import ru.itmo.airlines.core.dao.repository.FlightRepository;
import ru.itmo.airlines.core.dao.repository.SeatRepository;
import ru.itmo.airlines.core.dao.repository.RunReportRepository;
import ru.itmo.airlines.core.dao.repository.RunSettingsRepository;
import ru.itmo.airlines.core.dao.repository.TicketRepository;
import ru.itmo.airlines.core.exception.NotFoundException;
import ru.itmo.airlines.core.mapper.RunSettingsMapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RunReportService {

    private final RunReportRepository reportRepository;
    private final RunSettingsRepository settingsRepository;
    private final FlightRepository flightRepository;
    private final TicketRepository ticketRepository;
    private final SeatRepository seatRepository;
    private final RunSettingsMapper settingsMapper;

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public RunReportResponse get(UUID runId) {
        var report = reportRepository.findById(runId)
                .orElseThrow(() -> NotFoundException.of("Отчёт прогона", runId));
        var flight = flightRepository.findByRun_Id(runId).orElseThrow();
        var settings = settingsRepository.findById(runId).orElseThrow();
        var occupied = ticketRepository.findByFlight_Id(flight.getId()).stream()
                .filter(ticket -> ticket.getStatus() == TicketStatus.CHECKED_IN && ticket.getSeat() != null)
                .map(ticket -> ticket.getSeat().getId())
                .collect(Collectors.toSet());
        var seats = seatRepository.findByFlight_Id(flight.getId()).stream()
                .map(seat -> new ReportSeat(seat.getId(), seat.getSeatNumber(), seat.getCabinClass(),
                        occupied.contains(seat.getId())))
                .toList();
        var stored = report.getSummary();
        var summary = new ReportSummary(readMetrics(stored.get("total")))
                .economy(readMetrics(stored.get("economy")))
                .business(readMetrics(stored.get("business")));
        return new RunReportResponse(runId, report.getCreatedAt().atOffset(ZoneOffset.UTC),
                summary, settingsMapper.toResponse(settingsMapper.toDto(settings)), seats)
                .analytics(report.getAnalytics());
    }

    @Transactional
    public void create(RunEntity run, Instant createdAt, RunAnalytics analytics) {
        if (reportRepository.existsById(run.getId())) {
            throw new IllegalStateException("Отчёт прогона уже существует");
        }
        var flight = flightRepository.findByRun_Id(run.getId()).orElseThrow(() -> new IllegalStateException("Рейс прогона не найден"));
        var settings = settingsRepository.findById(run.getId()).orElseThrow(() -> new IllegalStateException("Настройки прогона не найдены"));
        List<TicketEntity> tickets = ticketRepository.findByFlight_Id(flight.getId());
        if (tickets.stream().anyMatch(t -> t.getStatus() == TicketStatus.PURCHASED)) {
            throw new IllegalStateException("Перед формированием отчёта необходимо закрыть регистрацию");
        }
        var economy = metrics(tickets, CabinClass.ECONOMY, flight.getEconomySeats(), settings);
        var business = metrics(tickets, CabinClass.BUSINESS, flight.getBusinessSeats(), settings);
        Map<String, Object> total = new LinkedHashMap<>();
        for (String field : List.of("capacity", "tickets_sold", "voluntary_returns", "no_shows", "denied_boarding", "passengers_flown")) {
            total.put(field, count(economy, field) + count(business, field));
        }
        for (String field : List.of("gross_sales", "ticket_refund_amount", "voluntary_refund_amount",
                "denied_refund_amount", "compensations", "passenger_costs")) {
            total.put(field, amount(economy, field).add(amount(business, field)));
        }
        total.put("load_factor", ratio(BigDecimal.valueOf(count(total, "passengers_flown")).multiply(BigDecimal.valueOf(100)), count(total, "capacity")));
        total.put("avg_ticket_price", ratio(amount(total, "gross_sales"), count(total, "tickets_sold")));
        BigDecimal fixedCost = settings.getCosts().getFixedFlightCost();
        total.put("fixed_flight_cost", fixedCost);
        total.put("profit", amount(total, "gross_sales").subtract(amount(total, "ticket_refund_amount")).subtract(amount(total, "compensations")).subtract(amount(total, "passenger_costs")).subtract(fixedCost));
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("total", total);
        summary.put("business", flight.getBusinessSeats() == 0 ? null : business);
        summary.put("economy", flight.getEconomySeats() == 0 ? null : economy);
        if (analytics != null) {
            ReportAnalyticsValidator.validate(analytics, economy, business, total, settings);
        }
        RunReportEntity report = new RunReportEntity();
        report.setRun(run);
        report.setCreatedAt(createdAt);
        report.setSummary(summary);
        report.setAnalytics(analytics);
        reportRepository.save(report);
    }

    private Map<String, Object> metrics(List<TicketEntity> allTickets, CabinClass cabinClass, int capacity, RunSettingsEntity settings) {
        List<TicketEntity> tickets = allTickets.stream().filter(ticket -> ticket.getCabinClass() == cabinClass).toList();
        long returned = number(tickets, TicketStatus.REFUNDED);
        long noShows = number(tickets, TicketStatus.NO_SHOW);
        long denied = number(tickets, TicketStatus.DENIED_BOARDING);
        long flown = number(tickets, TicketStatus.CHECKED_IN);
        BigDecimal gross = tickets.stream().map(TicketEntity::getPrice).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal voluntaryRefunds = refundedAmount(tickets, TicketStatus.REFUNDED);
        BigDecimal deniedRefunds = refundedAmount(tickets, TicketStatus.DENIED_BOARDING);
        var overbooking = cabinClass == CabinClass.ECONOMY ? settings.getOverbooking().getECONOMY() : settings.getOverbooking().getBUSINESS();
        BigDecimal compensation = BigDecimal.ZERO;
        if (overbooking != null && Boolean.TRUE.equals(overbooking.getEnabled())) {
            compensation = overbooking.getCompensation();
        }
        var costs = settings.getCosts().getPerPassengerCost();
        BigDecimal cost = cabinClass == CabinClass.ECONOMY ? costs.getECONOMY() : costs.getBUSINESS();
        if (capacity == 0) {
            cost = BigDecimal.ZERO;
        }
        if (cost == null) {
            throw new IllegalStateException("Не заданы расходы выбранного класса");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("capacity", (long) capacity);
        result.put("tickets_sold", (long) tickets.size());
        result.put("voluntary_returns", returned);
        result.put("no_shows", noShows);
        result.put("denied_boarding", denied);
        result.put("passengers_flown", flown);
        result.put("load_factor", ratio(BigDecimal.valueOf(flown).multiply(BigDecimal.valueOf(100)), capacity));
        result.put("gross_sales", gross);
        result.put("ticket_refund_amount", voluntaryRefunds.add(deniedRefunds));
        result.put("voluntary_refund_amount", voluntaryRefunds);
        result.put("denied_refund_amount", deniedRefunds);
        result.put("compensations", compensation.multiply(BigDecimal.valueOf(denied)));
        result.put("passenger_costs", cost.multiply(BigDecimal.valueOf(flown)));
        result.put("avg_ticket_price", ratio(gross, tickets.size()));
        return result;
    }

    private long number(List<TicketEntity> tickets, TicketStatus status) {
        return tickets.stream().filter(ticket -> ticket.getStatus() == status).count();
    }

    private BigDecimal refundedAmount(List<TicketEntity> tickets, TicketStatus status) {
        return tickets.stream().filter(ticket -> ticket.getStatus() == status)
                .map(TicketEntity::getPrice).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private ReportMetrics readMetrics(Object value) {
        if (!(value instanceof Map<?, ?> fields)) {
            return null;
        }
        return new ReportMetrics(
                integer(fields, "capacity"), integer(fields, "tickets_sold"),
                integer(fields, "voluntary_returns"), integer(fields, "no_shows"),
                integer(fields, "denied_boarding"), integer(fields, "passengers_flown"),
                decimal(fields, "load_factor"), decimal(fields, "gross_sales"),
                decimal(fields, "ticket_refund_amount"), decimal(fields, "compensations"),
                decimal(fields, "passenger_costs"))
                .voluntaryRefundAmount(decimal(fields, "voluntary_refund_amount"))
                .deniedRefundAmount(decimal(fields, "denied_refund_amount"))
                .avgTicketPrice(decimal(fields, "avg_ticket_price"))
                .fixedFlightCost(decimal(fields, "fixed_flight_cost"))
                .profit(decimal(fields, "profit"));
    }

    private int integer(Map<?, ?> values, String field) {
        return ((Number) values.get(field)).intValue();
    }

    private BigDecimal decimal(Map<?, ?> values, String field) {
        return values.get(field) instanceof Number number ? new BigDecimal(number.toString()) : null;
    }

    private long count(Map<String, Object> values, String field) {
        return ((Number) values.get(field)).longValue();
    }

    private BigDecimal amount(Map<String, Object> values, String field) {
        return (BigDecimal) values.get(field);
    }

    private BigDecimal ratio(BigDecimal numerator, long denominator) {
        return denominator == 0 ? null : numerator.divide(BigDecimal.valueOf(denominator), 2, RoundingMode.HALF_UP);
    }
}

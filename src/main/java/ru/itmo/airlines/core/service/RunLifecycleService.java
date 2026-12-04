package ru.itmo.airlines.core.service;

import ru.itmo.airlines.core.api.model.RunAnalytics;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.itmo.airlines.core.dao.entity.RunCommandEntity;
import ru.itmo.airlines.core.dao.entity.RunEntity;
import ru.itmo.airlines.core.dao.repository.*;
import ru.itmo.airlines.core.dto.CreateFlightDto;
import ru.itmo.airlines.core.dto.StartRunDto;
import ru.itmo.airlines.core.exception.BadRequestException;
import ru.itmo.airlines.core.exception.ConflictException;
import ru.itmo.airlines.core.exception.NotFoundException;
import ru.itmo.airlines.core.mapper.RunSettingsMapper;
import ru.itmo.airlines.core.model.AccountOwnerType;
import ru.itmo.airlines.core.model.RunStatus;
import ru.itmo.airlines.core.util.TimeProvider;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RunLifecycleService {

    private final RunRepository runRepository;
    private final RunSettingsRepository settingsRepository;
    private final FlightRepository flightRepository;
    private final AccountRepository accountRepository;
    private final RunSettingsMapper settingsMapper;
    private final RunSettingsValidator settingsValidator;
    private final FlightService flightService;
    private final TimeProvider timeProvider;
    private final RunCommandRepository runCommandRepository;
    private final TicketService ticketService;
    private final RunReportService runReportService;

    @Transactional
    public StartRunDto start(UUID runId) {
        RunEntity run = runRepository.findByIdForUpdate(runId).orElseThrow(() -> NotFoundException.of("Прогон", runId));
        if (run.getStatus() == RunStatus.RUNNING || run.getStatus() == RunStatus.PAUSED) {
            return getExistingStart(runId);
        }
        if (run.getStatus() != RunStatus.DRAFT) {
            throw new ConflictException("Нельзя запустить завершённый прогон");
        }
        var settings = settingsRepository.findById(runId).orElseThrow(() -> new BadRequestException("Перед запуском необходимо сохранить настройки прогона"));
        settingsValidator.validate(settingsMapper.toPutDto(settings));
        if (flightRepository.existsByRun_Id(runId)) {
            throw new ConflictException("У черновика уже есть рейс. " + "Для запуска нужен прогон без заранее созданного рейса");
        }
        var seats = settings.getFlight().getSeats();
        var flight = flightService.createFlight(new CreateFlightDto(runId, seats.getECONOMY(), seats.getBUSINESS()));
        run.setStartedAt(timeProvider.now());
        run.setStatus(RunStatus.RUNNING);
        return new StartRunDto(flight.id(), flight.airlineAccountId());
    }

    private StartRunDto getExistingStart(UUID runId) {
        var flight = flightRepository.findByRun_Id(runId).orElseThrow(() -> new IllegalStateException("У запущенного прогона отсутствует рейс"));
        var account = accountRepository.findByRun_IdAndOwnerType(runId, AccountOwnerType.AIRLINE).orElseThrow(() -> new IllegalStateException("У запущенного прогона отсутствует счёт авиакомпании"));
        return new StartRunDto(flight.getId(), account.getId());
    }

    @Transactional
    public void pause(UUID runId, String idempotencyKey) {
        changeStatus(runId, idempotencyKey, "PAUSE", Set.of(RunStatus.RUNNING), RunStatus.PAUSED, null);
    }

    @Transactional
    public void resume(UUID runId, String idempotencyKey) {
        changeStatus(runId, idempotencyKey, "RESUME", Set.of(RunStatus.PAUSED), RunStatus.RUNNING, null);
    }

    @Transactional
    public void cancel(UUID runId, String idempotencyKey) {
        changeStatus(runId, idempotencyKey, "CANCEL", Set.of(RunStatus.RUNNING, RunStatus.PAUSED), RunStatus.CANCELLED, null);
    }

    @Transactional
    public void fail(UUID runId, String idempotencyKey, String reason) {
        if (reason == null || reason.isEmpty()) {
            throw new BadRequestException("Необходимо указать причину сбоя");
        }
        changeStatus(runId, idempotencyKey, "FAIL", Set.of(RunStatus.RUNNING, RunStatus.PAUSED), RunStatus.FAILED, reason);
    }

    private void changeStatus(UUID runId, String idempotencyKey, String commandType, Set<RunStatus> allowedStatuses, RunStatus targetStatus, String reason) {
        if (idempotencyKey == null || idempotencyKey.isEmpty()) {
            throw new BadRequestException("Необходимо передать заголовок Idempotency-Key");
        }
        RunEntity run = runRepository.findByIdForUpdate(runId)
            .orElseThrow(() -> NotFoundException.of("Прогон", runId));
        var previousCommand = runCommandRepository.findByRun_IdAndIdempotencyKey(runId, idempotencyKey);
        if (previousCommand.isPresent()) {
            RunCommandEntity previous = previousCommand.get();
            if (!previous.getCommandType().equals(commandType) || !Objects.equals(previous.getReason(), reason)) {
                throw new ConflictException("Этот Idempotency-Key уже использован " + "для другой команды или с другими параметрами");
            }
            return;
        }
        if (!allowedStatuses.contains(run.getStatus())) {
            throw new ConflictException("Нельзя выполнить команду при текущем статусе прогона: " + run.getStatus());
        }
        var now = timeProvider.now();
        run.setStatus(targetStatus);
        if (targetStatus == RunStatus.CANCELLED || targetStatus == RunStatus.FAILED) {
            run.setFinishedAt(now);
        }
        RunCommandEntity command = new RunCommandEntity();
        command.setRun(run);
        command.setIdempotencyKey(idempotencyKey);
        command.setCommandType(commandType);
        command.setReason(reason);
        command.setCreatedAt(now);
        runCommandRepository.save(command);
    }

    @Transactional
    public void finish(UUID runId, RunAnalytics analytics) {
        RunEntity run = runRepository.findByIdForUpdate(runId)
            .orElseThrow(() -> NotFoundException.of("Прогон", runId));
        if (run.getStatus() == RunStatus.FINISHED) {
            return;
        }
        if (run.getStatus() != RunStatus.RUNNING) {
            throw new ConflictException("Завершить можно только работающий прогон");
        }
        var flight = flightRepository.findByRun_Id(runId)
            .orElseThrow(() -> new IllegalStateException("У прогона отсутствует рейс"));
        ticketService.closeCheckIn(flight.getId());
        var now = timeProvider.now();
        runReportService.create(run, now, analytics);
        run.setStatus(RunStatus.FINISHED);
        run.setFinishedAt(now);
    }
}

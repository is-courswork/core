package ru.itmo.airlines.core.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.itmo.airlines.core.dao.entity.RunEntity;
import ru.itmo.airlines.core.dao.repository.AccountRepository;
import ru.itmo.airlines.core.dao.repository.FlightRepository;
import ru.itmo.airlines.core.dao.repository.RunRepository;
import ru.itmo.airlines.core.dao.repository.RunSettingsRepository;
import ru.itmo.airlines.core.dto.CreateFlightDto;
import ru.itmo.airlines.core.dto.StartRunDto;
import ru.itmo.airlines.core.exception.BadRequestException;
import ru.itmo.airlines.core.exception.ConflictException;
import ru.itmo.airlines.core.exception.NotFoundException;
import ru.itmo.airlines.core.mapper.RunSettingsMapper;
import ru.itmo.airlines.core.model.AccountOwnerType;
import ru.itmo.airlines.core.model.RunStatus;
import ru.itmo.airlines.core.util.TimeProvider;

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

    @Transactional
    public StartRunDto start(UUID runId) {
        RunEntity run = runRepository.findByIdForUpdate(runId).orElseThrow(() -> NotFoundException.of("Прогон", runId));
        if (run.getStatus() == RunStatus.RUNNING || run.getStatus() == RunStatus.PAUSED) {
            return getExistingStart(runId);
        }
        if (run.getStatus() != RunStatus.DRAFT) {
            throw new ConflictException("Нельзя запустить завершённый прогон");
        }
        var settings = settingsRepository
            .findById(runId)
            .orElseThrow(() -> new BadRequestException("Перед запуском необходимо сохранить настройки прогона"));
        settingsValidator.validate(settingsMapper.toPutDto(settings));
        if (flightRepository.existsByRun_Id(runId)) {
            throw new ConflictException("У черновика уже есть рейс. " + "Для запуска нужен прогон без заранее созданного рейса");
        }
        var seats = settings.getFlight().getSeats();
        var flight = flightService
            .createFlight(new CreateFlightDto(runId, seats.getECONOMY(), seats.getBUSINESS()));
        run.setStartedAt(timeProvider.now());
        run.setStatus(RunStatus.RUNNING);
        return new StartRunDto(flight.id(), flight.airlineAccountId());
    }

    private StartRunDto getExistingStart(UUID runId) {
        var flight = flightRepository
            .findByRun_Id(runId)
            .orElseThrow(() -> new IllegalStateException("У запущенного прогона отсутствует рейс"));
        var account = accountRepository
            .findByRun_IdAndOwnerType(runId, AccountOwnerType.AIRLINE)
            .orElseThrow(() -> new IllegalStateException("У запущенного прогона отсутствует счёт авиакомпании"));
        return new StartRunDto(flight.getId(), account.getId());
    }
}

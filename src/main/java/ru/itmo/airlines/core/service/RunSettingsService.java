package ru.itmo.airlines.core.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.itmo.airlines.core.dao.entity.RunSettingsEntity;
import ru.itmo.airlines.core.dao.repository.RunRepository;
import ru.itmo.airlines.core.dao.repository.RunSettingsRepository;
import ru.itmo.airlines.core.dto.PutRunSettingsDto;
import ru.itmo.airlines.core.dto.RunSettingsDto;
import ru.itmo.airlines.core.exception.ConflictException;
import ru.itmo.airlines.core.exception.NotFoundException;
import ru.itmo.airlines.core.mapper.RunSettingsMapper;
import ru.itmo.airlines.core.model.RunStatus;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RunSettingsService {

    private final RunRepository runRepository;
    private final RunSettingsRepository settingsRepository;
    private final RunSettingsMapper settingsMapper;
    private final RunSettingsValidator settingsValidator;

    @Transactional(readOnly = true)
    public RunSettingsDto get(UUID runId) {
        RunSettingsEntity entity = settingsRepository.findById(runId).orElseThrow(() -> NotFoundException.of("Набор настроек прогона", runId));

        return settingsMapper.toDto(entity);
    }

    @Transactional
    public SaveResult put(UUID runId, PutRunSettingsDto dto) {
        var run = runRepository.findByIdForUpdate(runId).orElseThrow(() -> NotFoundException.of("Прогон", runId));

        if (run.getStatus() != RunStatus.DRAFT) {
            throw new ConflictException("Настройки можно изменять только в статусе DRAFT");
        }

        settingsValidator.validate(dto);

        var existing = settingsRepository.findById(runId);
        boolean created = existing.isEmpty();

        RunSettingsEntity entity = existing.orElseGet(() -> {
            RunSettingsEntity settings = new RunSettingsEntity();
            settings.setRun(run);
            return settings;
        });

        settingsMapper.updateEntity(dto, entity);

        RunSettingsEntity saved = settingsRepository.save(entity);

        return new SaveResult(settingsMapper.toDto(saved), created);
    }

    public record SaveResult(RunSettingsDto settings, boolean created) {
    }
}

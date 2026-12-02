package ru.itmo.airlines.core.dao.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.itmo.airlines.core.dao.entity.RunSettingsEntity;

import java.util.UUID;

public interface RunSettingsRepository
    extends JpaRepository<RunSettingsEntity, UUID> {
}

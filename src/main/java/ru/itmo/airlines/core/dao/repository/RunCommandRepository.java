package ru.itmo.airlines.core.dao.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.itmo.airlines.core.dao.entity.RunCommandEntity;

import java.util.Optional;
import java.util.UUID;

public interface RunCommandRepository
    extends JpaRepository<RunCommandEntity, UUID> {

    Optional<RunCommandEntity> findByRun_IdAndIdempotencyKey(
        UUID runId,
        String idempotencyKey
    );
}

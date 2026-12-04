package ru.itmo.airlines.core.dao.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.itmo.airlines.core.dao.entity.RunReportEntity;

import java.util.UUID;

public interface RunReportRepository
    extends JpaRepository<RunReportEntity, UUID> {
}

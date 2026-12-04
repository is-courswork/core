package ru.itmo.airlines.core.dao.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.itmo.airlines.core.dao.entity.PassengerEntity;

import java.util.UUID;

public interface PassengerRepository
    extends JpaRepository<PassengerEntity, UUID> {
}

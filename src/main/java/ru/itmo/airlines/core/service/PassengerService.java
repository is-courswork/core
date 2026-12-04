package ru.itmo.airlines.core.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.itmo.airlines.core.dao.entity.AccountEntity;
import ru.itmo.airlines.core.dao.entity.PassengerEntity;
import ru.itmo.airlines.core.dao.entity.RunEntity;
import ru.itmo.airlines.core.dao.repository.AccountRepository;
import ru.itmo.airlines.core.dao.repository.PassengerRepository;
import ru.itmo.airlines.core.dao.repository.RunRepository;
import ru.itmo.airlines.core.dto.CreatePassengerDto;
import ru.itmo.airlines.core.dto.PassengerDto;
import ru.itmo.airlines.core.exception.BadRequestException;
import ru.itmo.airlines.core.exception.NotFoundException;
import ru.itmo.airlines.core.mapper.PassengerMapper;
import ru.itmo.airlines.core.model.AccountOwnerType;

import java.math.BigDecimal;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PassengerService {

    private final RunRepository runRepository;
    private final AccountRepository accountRepository;
    private final PassengerRepository passengerRepository;
    private final PassengerMapper passengerMapper;

    @Transactional
    public PassengerDto create(CreatePassengerDto dto) {
        if (dto.runId() == null) {
            throw new BadRequestException("Необходимо указать прогон");
        }
        if (dto.fullName() == null || dto.fullName().isBlank() || dto.fullName().length() > 160) {
            throw new BadRequestException("Имя пассажира должно содержать от 1 до 160 символов " + "и не состоять только из пробелов");
        }
        RunEntity run = runRepository.findByIdForUpdate(dto.runId())
            .orElseThrow(() -> NotFoundException.of("Прогон", dto.runId()));
        AccountEntity account = new AccountEntity();
        account.setRun(run);
        account.setOwnerType(AccountOwnerType.PASSENGER);
        account.setBalance(BigDecimal.ZERO);
        account = accountRepository.save(account);
        PassengerEntity passenger = passengerMapper.toEntity(dto);
        passenger.setRun(run);
        passenger.setAccount(account);
        passenger = passengerRepository.save(passenger);
        return passengerMapper.toDto(passenger);
    }

    @Transactional(readOnly = true)
    public PassengerDto get(UUID passengerId) {
        PassengerEntity passenger = passengerRepository
            .findById(passengerId).orElseThrow(() -> NotFoundException.of("Пассажир", passengerId));
        return passengerMapper.toDto(passenger);
    }
}

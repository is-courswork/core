package ru.itmo.airlines.core.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import ru.itmo.airlines.core.api.model.CreatePassengerRequest;
import ru.itmo.airlines.core.api.model.PassengerResponse;
import ru.itmo.airlines.core.dao.entity.PassengerEntity;
import ru.itmo.airlines.core.dto.CreatePassengerDto;
import ru.itmo.airlines.core.dto.PassengerDto;

@Mapper
public interface PassengerMapper {

    CreatePassengerDto toDto(CreatePassengerRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "run", ignore = true)
    @Mapping(target = "account", ignore = true)
    PassengerEntity toEntity(CreatePassengerDto dto);

    @Mapping(target = "runId", source = "run.id")
    @Mapping(target = "accountId", source = "account.id")
    PassengerDto toDto(PassengerEntity entity);

    PassengerResponse toResponse(PassengerDto dto);
}

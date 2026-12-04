package ru.itmo.airlines.core.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import ru.itmo.airlines.core.api.model.PutRunSettingsRequest;
import ru.itmo.airlines.core.api.model.RunSettingsResponse;
import ru.itmo.airlines.core.dao.entity.RunSettingsEntity;
import ru.itmo.airlines.core.dto.PutRunSettingsDto;
import ru.itmo.airlines.core.dto.RunSettingsDto;

@Mapper
public interface RunSettingsMapper {

    PutRunSettingsDto toDto(PutRunSettingsRequest request);

    PutRunSettingsDto toPutDto(RunSettingsEntity entity);

    RunSettingsDto toDto(RunSettingsEntity entity);

    RunSettingsResponse toResponse(RunSettingsDto dto);

    @Mapping(target = "runId", ignore = true)
    @Mapping(target = "run", ignore = true)
    void updateEntity(
        PutRunSettingsDto dto,
        @MappingTarget RunSettingsEntity entity
    );
}

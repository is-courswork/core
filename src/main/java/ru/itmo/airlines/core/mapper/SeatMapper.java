package ru.itmo.airlines.core.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import ru.itmo.airlines.core.api.model.SeatResponse;
import ru.itmo.airlines.core.dao.entity.SeatEntity;
import ru.itmo.airlines.core.dto.SeatDto;

@Mapper
public interface SeatMapper {

    @Mapping(target = "flightId", source = "flight.id")
    SeatDto toDto(SeatEntity entity);

    SeatResponse toResponse(SeatDto dto);
}

package ru.itmo.airlines.core.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import ru.itmo.airlines.core.api.model.CabinOverbookingSettings;
import ru.itmo.airlines.core.api.model.CabinPricingSettings;
import ru.itmo.airlines.core.dao.repository.AirportRepository;
import ru.itmo.airlines.core.dto.PutRunSettingsDto;
import ru.itmo.airlines.core.exception.BadRequestException;

import java.math.BigDecimal;
import java.time.Duration;

@Component
@RequiredArgsConstructor
public class RunSettingsValidator {

    private final AirportRepository airportRepository;

    public void validate(PutRunSettingsDto dto) {
        var timing = dto.timing();

        if (timing.getCheckInStart() <= timing.getCheckInEnd()) {
            throw new BadRequestException("Регистрация должна открываться раньше, чем закрывается: " + "check_in_start должен быть больше check_in_end");
        }

        var timeUntilDeparture = Duration.between(timing.getSalesStart(), timing.getDeparture());
        if (timeUntilDeparture.compareTo(Duration.ofMinutes(timing.getCheckInStart())) <= 0) {
            throw new BadRequestException("Начало продаж должно быть раньше открытия регистрации");
        }
        if (timing.getRefundEnd() < timing.getCheckInEnd()) {
            throw new BadRequestException("Возвраты должны закончиться не позднее закрытия регистрации");
        }
        if (timeUntilDeparture.compareTo(Duration.ofMinutes(timing.getRefundEnd())) < 0) {
            throw new BadRequestException("Возвраты не могут закончиться раньше начала продаж");
        }

        var flight = dto.flight();

        checkAirport(flight.getDepartureAirport());
        checkAirport(flight.getArrivalAirport());

        if (flight.getDepartureAirport().equals(flight.getArrivalAirport())) {
            throw new BadRequestException("Аэропорты вылета и прилёта должны различаться");
        }

        validateCabin("ECONOMY", flight.getSeats().getECONOMY(), dto.pricing().getECONOMY(), dto.overbooking().getECONOMY(), dto.costs().getPerPassengerCost().getECONOMY());

        validateCabin("BUSINESS", flight.getSeats().getBUSINESS(), dto.pricing().getBUSINESS(), dto.overbooking().getBUSINESS(), dto.costs().getPerPassengerCost().getBUSINESS());
    }

    private void checkAirport(String code) {
        if (!airportRepository.existsById(code)) {
            throw new BadRequestException("Аэропорт " + code + " отсутствует в справочнике");
        }
    }

    private void validateCabin(String cabin, int seats, CabinPricingSettings pricing, CabinOverbookingSettings overbooking, BigDecimal passengerCost) {
        if (seats == 0) {
            if (pricing != null || overbooking != null || passengerCost != null) {
                throw new BadRequestException("Для класса " + cabin + " без мест настройки цен, овербукинга " + "и расходов должны отсутствовать");
            }
            return;
        }

        if (pricing == null || overbooking == null || passengerCost == null) {
            throw new BadRequestException("Для класса " + cabin + " необходимо указать цены, овербукинг " + "и расходы на пассажира");
        }

        if (Boolean.TRUE.equals(pricing.getDynamicEnabled())) {
            if (pricing.getMinPrice() == null || pricing.getMaxPrice() == null || pricing.getLoadWeight() == null || pricing.getTimeWeight() == null) {
                throw new BadRequestException("Для динамической цены класса " + cabin + " нужны min_price, max_price, " + "load_weight и time_weight");
            }

            if (pricing.getMinPrice().compareTo(pricing.getBasePrice()) > 0 || pricing.getBasePrice().compareTo(pricing.getMaxPrice()) > 0) {
                throw new BadRequestException("Для класса " + cabin + " должно выполняться: " + "min_price <= base_price <= max_price");
            }
        }

        if (Boolean.TRUE.equals(overbooking.getEnabled())) {
            var compensation = overbooking.getCompensation();
            if (overbooking.getExtraSeats() == null || compensation == null) {
                throw new BadRequestException("Для овербукинга класса " + cabin + " нужны extra_seats и compensation");
            }
            if (compensation.stripTrailingZeros().scale() > 2) {
                throw new BadRequestException("Компенсация за овербукинг в классе " + cabin
                    + " должна быть указана с точностью до копейки");
            }
        }
    }
}

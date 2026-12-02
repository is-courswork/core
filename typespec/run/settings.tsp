import "@typespec/http";
import "@typespec/openapi";

import "../common/types.tsp";
import "../common/errors.tsp";
import "../airport/airport.tsp";

using Http;
using OpenAPI;

namespace Airlines.Core;

model SimulationSettings {
  /** Зерно генератора случайных чисел. */
  seed: int64;

  /** Множитель спроса; обычное значение — 1. */
  @minValue(0)
  demand_multiplier: decimal;
}

model TimingSettings {
  /** Начало продаж, дата и время в UTC. */
  sales_start: utcDateTime;

  /** Вылет, дата и время в UTC. */
  departure: utcDateTime;

  /** За сколько минут до вылета начинается регистрация. */
  @minValue(0)
  check_in_start: int32;

  /** За сколько минут до вылета заканчивается регистрация. */
  @minValue(0)
  check_in_end: int32;

  /** За сколько минут до вылета прекращаются возвраты. */
  @minValue(0)
  refund_end: int32;
}

model SeatsSettings {
  @minValue(0)
  ECONOMY: int32;

  @minValue(0)
  BUSINESS: int32;
}

model FlightSettings {
  departure_airport: iataCode;
  arrival_airport: iataCode;
  seats: SeatsSettings;
}

model CabinPricingSettings {
  @minValue(0)
  base_price: decimal;

  dynamic_enabled: boolean;

  /** Обязательно при dynamic_enabled = true. */
  @minValue(0)
  min_price?: decimal;

  /** Обязательно при dynamic_enabled = true. */
  @minValue(0)
  max_price?: decimal;

  /** Обязательно при dynamic_enabled = true. */
  @minValue(0)
  load_weight?: decimal;

  /** Обязательно при dynamic_enabled = true. */
  @minValue(0)
  time_weight?: decimal;
}

/** Ключ класса обязателен при наличии мест и отсутствует при их отсутствии. */
model PricingSettings {
  ECONOMY?: CabinPricingSettings;
  BUSINESS?: CabinPricingSettings;
}

model CabinOverbookingSettings {
  enabled: boolean;

  /** Дополнительные билеты сверх вместимости. Обязательно при enabled = true. */
  @minValue(0)
  extra_seats?: int32;

  /** Компенсация в рублях. Обязательно при enabled = true. */
  @minValue(0)
  compensation?: decimal;
}

/** Ключ класса обязателен при наличии мест и отсутствует при их отсутствии. */
model OverbookingSettings {
  ECONOMY?: CabinOverbookingSettings;
  BUSINESS?: CabinOverbookingSettings;
}

/** Расходы в рублях на одного перевезённого пассажира каждого класса с местами. */
model PerPassengerCosts {
  @minValue(0)
  ECONOMY?: decimal;

  @minValue(0)
  BUSINESS?: decimal;
}

model CostsSettings {
  @minValue(0)
  fixed_flight_cost: decimal;

  per_passenger_cost: PerPassengerCosts;
}

/** Полный набор настроек. PUT заменяет все шесть групп целиком. */
model PutRunSettingsRequest {
  simulation: SimulationSettings;
  timing: TimingSettings;
  flight: FlightSettings;
  pricing: PricingSettings;
  overbooking: OverbookingSettings;
  costs: CostsSettings;
}

model RunSettingsResponse {
  runId: uuid;
  simulation: SimulationSettings;
  timing: TimingSettings;
  flight: FlightSettings;
  pricing: PricingSettings;
  overbooking: OverbookingSettings;
  costs: CostsSettings;
}

@route("/run/{runId}/settings")
@tag("RunSettings")
interface RunSettings {
  /**
   * Получить настройки.
   * 404 — прогон не существует или настройки ещё не сохранены.
   */
  @get
  @operationId("getRunSettings")
  get(@path runId: uuid): RunSettingsResponse | NotFoundError;

  /**
   * Создать или полностью заменить настройки.
   * Разрешено только в статусе DRAFT, иначе 409.
   * 201 — настройки созданы впервые, 200 — заменены.
   * 400 — некорректные настройки, 404 — прогон не найден.
   */
  @put
  @operationId("putRunSettings")
  put(
    @path runId: uuid,
    @body request: PutRunSettingsRequest,
  ):
    | RunSettingsResponse
    | {
        @statusCode _: 201;
        @body body: RunSettingsResponse;
      }
    | BadRequestError
    | NotFoundError
    | ConflictError;
}

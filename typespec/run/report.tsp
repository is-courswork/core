import "@typespec/http";
import "@typespec/openapi";
import "../common/errors.tsp";
import "../common/types.tsp";
import "./settings.tsp";
import "../booking/flight.tsp";

using Http;
using OpenAPI;

namespace Airlines.Core;

enum BuyerSegment { LEISURE, BUSINESS }

model DemandOutcome {
  segment: BuyerSegment;
  preferredClass: CabinClass;
  @minValue(0) boughtEconomy: int32;
  @minValue(0) boughtBusiness: int32;
  @minValue(0) aboveBudget: int32;
  @minValue(0) noOffer: int32;
  @minValue(0) flown: int32;
}

model DemandProfile {
  /** Omitted for the full audience. */
  segment?: BuyerSegment;
  /** Counts at least 14 days, 3 to less than 14 days, and less than 3 days before departure. */
  @minItems(3) @maxItems(3) arrivals: int32[];
  economyBudget?: decimal;
  businessBudget?: decimal;
}

model ReportPoint {
  at: utcDateTime;
  /** Missing when the cabin is unavailable. */
  value?: decimal;
}

model CabinHistory {
  cabinClass: CabinClass;
  @minValue(0) peakActive: int32;
  limitReachedAt?: utcDateTime;
  @maxItems(30002) prices: ReportPoint[];
  @maxItems(10002) sales: ReportPoint[];
}

model RunAnalytics {
  @minValue(1) @maxValue(1) version: int32;
  @minLength(1) @maxLength(80) demandModel: string;
  @maxItems(4) groups: DemandOutcome[];
  @minItems(3) @maxItems(3) profiles: DemandProfile[];
  @minItems(1) @maxItems(2) cabins: CabinHistory[];
  @maxItems(20002) revenue: ReportPoint[];
}

model ReportSeat {
  seatId: uuid;
  seatNumber: string;
  cabinClass: CabinClass;
  occupied: boolean;
}

model ReportMetrics {
  capacity: int32;
  tickets_sold: int32;
  voluntary_returns: int32;
  no_shows: int32;
  denied_boarding: int32;
  passengers_flown: int32;
  load_factor: decimal;
  gross_sales: decimal;
  ticket_refund_amount: decimal;
  voluntary_refund_amount?: decimal;
  denied_refund_amount?: decimal;
  compensations: decimal;
  passenger_costs: decimal;
  avg_ticket_price?: decimal;
  /** Shared costs and profit are only filled for the flight total. */
  fixed_flight_cost?: decimal;
  profit?: decimal;
}

model ReportSummary {
  total: ReportMetrics;
  economy?: ReportMetrics;
  business?: ReportMetrics;
}

model RunReportResponse {
  runId: uuid;
  createdAt: utcDateTime;
  /** Final ticket and financial metrics, grouped by total, economy and business. */
  summary: ReportSummary;
  settings: RunSettingsResponse;
  seats: ReportSeat[];
  analytics?: RunAnalytics;
}

@route("/run/{runId}/report")
@tag("RunReport")
interface RunReport {
  @get
  @operationId("getRunReport")
  get(@path runId: uuid): RunReportResponse | NotFoundError;
}

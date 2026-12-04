package ru.itmo.airlines.core.service;

import ru.itmo.airlines.core.api.model.*;
import ru.itmo.airlines.core.dao.entity.RunSettingsEntity;
import ru.itmo.airlines.core.exception.BadRequestException;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

final class ReportAnalyticsValidator {
    private ReportAnalyticsValidator() {}

    static void validate(RunAnalytics data, Map<String, Object> economy, Map<String, Object> business,
                         Map<String, Object> total, RunSettingsEntity settings) {
        var audiences = new EnumMap<BuyerSegment, Long>(BuyerSegment.class);
        var groups = new HashSet<List<?>>();
        long economySales = 0;
        long businessSales = 0;
        long flown = 0;
        for (var group : data.getGroups()) {
            long bought = (long) group.getBoughtEconomy() + group.getBoughtBusiness();
            require(groups.add(List.of(group.getSegment(), group.getPreferredClass())) && group.getFlown() <= bought);
            audiences.merge(group.getSegment(), bought + group.getAboveBudget() + group.getNoOffer(), Long::sum);
            economySales += group.getBoughtEconomy();
            businessSales += group.getBoughtBusiness();
            flown += group.getFlown();
        }
        require(economySales == count(economy, "tickets_sold") && businessSales == count(business, "tickets_sold")
                && flown == count(total, "passengers_flown"));

        long audience = audiences.values().stream().mapToLong(Long::longValue).sum();
        var profiles = new HashSet<BuyerSegment>();
        require(audience <= 10_000 && data.getProfiles().size() == 3);
        for (var profile : data.getProfiles()) {
            require(profiles.add(profile.getSegment()));
            long expected = profile.getSegment() == null ? audience : audiences.getOrDefault(profile.getSegment(), 0L);
            require(profile.getArrivals().size() == 3 && profile.getArrivals().stream().allMatch(n -> n != null && n >= 0)
                    && profile.getArrivals().stream().mapToLong(Integer::longValue).sum() == expected);
        }

        var start = settings.getTiming().getSalesStart();
        var departure = settings.getTiming().getDeparture();
        var close = departure.minusMinutes(settings.getTiming().getCheckInStart());
        var cabins = new HashSet<CabinClass>();
        for (var cabin : data.getCabins()) {
            var type = cabin.getCabinClass();
            require(cabins.add(type));
            boolean isEconomy = type == CabinClass.ECONOMY;
            var metrics = isEconomy ? economy : business;
            var overbooking = isEconomy ? settings.getOverbooking().getECONOMY() : settings.getOverbooking().getBUSINESS();
            long capacity = count(metrics, "capacity");
            require(capacity > 0);
            long limit = capacity + (Boolean.TRUE.equals(overbooking.getEnabled()) ? overbooking.getExtraSeats() : 0);
            require(cabin.getPeakActive() <= Math.min(limit, count(metrics, "tickets_sold")));
            var reached = cabin.getLimitReachedAt();
            require((cabin.getPeakActive() == limit) == (reached != null));
            require(reached == null || (!reached.isBefore(start) && reached.isBefore(close)));
            validatePoints(cabin.getPrices(), start, close, true);
            validatePoints(cabin.getSales(), start, close, false);
            BigDecimal previous = BigDecimal.ZERO;
            for (var point : cabin.getSales()) {
                var value = point.getValue();
                require(value.compareTo(previous) >= 0 && value.stripTrailingZeros().scale() <= 0);
                previous = value;
            }
            require(previous.compareTo(BigDecimal.valueOf(count(metrics, "tickets_sold"))) == 0);
        }
        require(cabins.size() == (count(economy, "capacity") > 0 ? 1 : 0) + (count(business, "capacity") > 0 ? 1 : 0));
        validatePoints(data.getRevenue(), start, departure, false);
        var net = (BigDecimal) total.get("gross_sales");
        net = net.subtract((BigDecimal) total.get("ticket_refund_amount")).subtract((BigDecimal) total.get("compensations"));
        require(data.getRevenue().getLast().getValue().compareTo(net) == 0);
    }

    private static void validatePoints(List<ReportPoint> points, OffsetDateTime from, OffsetDateTime until, boolean gaps) {
        require(!points.isEmpty());
        var previous = from;
        for (var point : points) {
            require(!point.getAt().isBefore(previous) && !point.getAt().isAfter(until));
            var value = point.getValue();
            require(value == null ? gaps : value.stripTrailingZeros().scale() <= 2 && (!gaps || value.signum() >= 0));
            previous = point.getAt();
        }
    }

    private static long count(Map<String, Object> map, String field) {
        return ((Number) map.get(field)).longValue();
    }

    private static void require(boolean valid) {
        if (!valid) {
            throw new BadRequestException("Аналитика симуляции не согласована с итогом прогона");
        }
    }
}

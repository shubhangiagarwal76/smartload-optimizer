package com.shubhangiagarwal.loadoptimizer.service;

import com.shubhangiagarwal.loadoptimizer.dto.OptimizeRequest;
import com.shubhangiagarwal.loadoptimizer.dto.OptimizeResponse;
import com.shubhangiagarwal.loadoptimizer.dto.OrderDto;
import com.shubhangiagarwal.loadoptimizer.dto.TruckDto;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Core optimization logic.
 *
 * My approach: bitmask enumeration.
 * For n orders, I enumerate all 2^n subsets. Each subset is a bitmask
 * where bit-i = 1 means order-i is included in that combo.
 *
 * Why bitmask over DP? For n <= 22, this gives at most ~4M iterations
 * which Java handles easily under 800ms. Also easier to read and debug.
 *
 * Compatibility check happens before the search — I group orders by
 * (origin, destination, is_hazmat) so hazmat orders never get mixed
 * with regular ones, and orders from different lanes stay separate.
 */
@Service
public class LoadOptimizerService {

    // assignment says max 22 orders — beyond this, 2^n gets too large
    private static final int MAX_ORDERS = 22;

    public OptimizeResponse optimize(OptimizeRequest request) {
        TruckDto truck = request.getTruck();
        List<OrderDto> orders = request.getOrders();

        // nothing to do if no orders sent
        if (orders == null || orders.isEmpty()) {
            return buildResponse(truck, Collections.emptyList());
        }

        if (orders.size() > MAX_ORDERS) {
            throw new IllegalArgumentException(
                "Too many orders: max is " + MAX_ORDERS + ", got " + orders.size());
        }

        // reject duplicate order IDs — can't load the same order twice
        Set<String> seenIds = new HashSet<>();
        for (OrderDto order : orders) {
            if (!seenIds.add(order.getId())) {
                throw new IllegalArgumentException(
                    "Duplicate order ID found: " + order.getId());
            }
        }

        // basic sanity check on dates
        for (OrderDto order : orders) {
            if (order.getPickupDate() != null && order.getDeliveryDate() != null
                    && order.getPickupDate().isAfter(order.getDeliveryDate())) {
                throw new IllegalArgumentException(
                    "Order " + order.getId() + " has pickupDate after deliveryDate — that's not possible");
            }
        }

        // split orders into compatibility groups before searching
        // two orders are compatible only if same lane AND same hazmat status
        Map<String, List<OrderDto>> groups = orders.stream()
            .collect(Collectors.groupingBy(this::compatibilityKey));

        long bestPayout = 0;
        List<OrderDto> bestSelection = Collections.emptyList();

        // run bitmask search independently per group, keep global best
        for (List<OrderDto> group : groups.values()) {
            SubsetResult result = findBestSubset(group, truck);
            if (result.totalPayout() > bestPayout) {
                bestPayout = result.totalPayout();
                bestSelection = result.selectedOrders();
            }
        }

        return buildResponse(truck, bestSelection);
    }

    /**
     * Tries every possible combination of orders in this group.
     *
     * Each number from 1 to 2^n-1 represents a unique combination.
     * Bit i being set means order i is included.
     * e.g. for 3 orders: mask=5 (binary 101) = order 0 + order 2
     *
     * I keep track of the mask with highest payout that still fits the truck.
     */
    private SubsetResult findBestSubset(List<OrderDto> orders, TruckDto truck) {
        int n = orders.size();
        long bestPayout = 0;
        int bestMask = 0;

        for (int mask = 1; mask < (1 << n); mask++) {
            long totalWeight = 0;
            long totalVolume = 0;
            long totalPayout = 0;
            boolean overCapacity = false;

            for (int i = 0; i < n; i++) {
                if ((mask & (1 << i)) != 0) {
                    OrderDto o = orders.get(i);
                    totalWeight += o.getWeightLbs();
                    totalVolume += o.getVolumeCuft();
                    totalPayout += o.getPayoutCents();

                    // no point checking the rest once we're over limit
                    if (totalWeight > truck.getMaxWeightLbs()
                            || totalVolume > truck.getMaxVolumeCuft()) {
                        overCapacity = true;
                        break;
                    }
                }
            }

            if (!overCapacity && totalPayout > bestPayout) {
                bestPayout = totalPayout;
                bestMask = mask;
            }
        }

        // reconstruct which orders the winning mask represents
        List<OrderDto> selected = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            if ((bestMask & (1 << i)) != 0) {
                selected.add(orders.get(i));
            }
        }

        return new SubsetResult(bestPayout, selected);
    }

    /**
     * Builds the response and calculates utilization percentages.
     *
     * The rounding trick: multiply by 10000, round, divide by 100
     * gives clean 2 decimal places without float weirdness.
     * e.g. 30000/44000 -> 6818.18 -> round -> 6818 -> /100 -> 68.18
     */
    private OptimizeResponse buildResponse(TruckDto truck, List<OrderDto> selected) {
        long totalWeight = selected.stream().mapToLong(OrderDto::getWeightLbs).sum();
        long totalVolume = selected.stream().mapToLong(OrderDto::getVolumeCuft).sum();
        long totalPayout = selected.stream().mapToLong(OrderDto::getPayoutCents).sum();

        double weightUtil = Math.round(totalWeight * 10_000.0 / truck.getMaxWeightLbs()) / 100.0;
        double volumeUtil = Math.round(totalVolume * 10_000.0 / truck.getMaxVolumeCuft()) / 100.0;

        return OptimizeResponse.builder()
            .truckId(truck.getId())
            .selectedOrderIds(selected.stream().map(OrderDto::getId).collect(Collectors.toList()))
            .totalPayoutCents(totalPayout)
            .totalWeightLbs(totalWeight)
            .totalVolumeCuft(totalVolume)
            .utilizationWeightPercent(weightUtil)
            .utilizationVolumePercent(volumeUtil)
            .build();
    }

    /**
     * Two orders can ride together only if they share the same
     * origin city, destination city, AND hazmat status.
     * I normalize city names so "Los Angeles" and "los angeles " don't
     * get treated as different cities due to casing or trailing spaces.
     */
    private String compatibilityKey(OrderDto order) {
        return normalize(order.getOrigin())
            + "|" + normalize(order.getDestination())
            + "|" + order.isHazmat();
    }

    private String normalize(String city) {
        return city == null ? "" : city.trim().toLowerCase();
    }

    // simple record to pass results back from findBestSubset
    private record SubsetResult(long totalPayout, List<OrderDto> selectedOrders) {}
}

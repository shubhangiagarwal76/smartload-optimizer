package com.shubhangiagarwal.loadoptimizer.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class OptimizeResponse {

    private String truckId;
    private List<String> selectedOrderIds;

    // payout in cents — keeping it as long all the way to the response
    private long totalPayoutCents;
    private long totalWeightLbs;
    private long totalVolumeCuft;

    // these are the only doubles in the whole project — just for display %
    private double utilizationWeightPercent;
    private double utilizationVolumePercent;
}

package com.shubhangiagarwal.loadoptimizer.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class TruckDto {

    @NotBlank(message = "Truck ID must not be blank")
    private String id;

    // weight and volume must be positive — zero capacity makes no sense
    @Positive(message = "Max weight must be a positive value")
    private long maxWeightLbs;

    @Positive(message = "Max volume must be a positive value")
    private long maxVolumeCuft;
}

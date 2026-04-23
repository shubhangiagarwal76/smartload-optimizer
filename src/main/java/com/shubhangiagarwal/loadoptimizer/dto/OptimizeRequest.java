package com.shubhangiagarwal.loadoptimizer.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class OptimizeRequest {

    @NotNull(message = "Truck details are required")
    @Valid
    private TruckDto truck;

    @NotNull(message = "Orders list is required")
    @Valid
    private List<OrderDto> orders;
}

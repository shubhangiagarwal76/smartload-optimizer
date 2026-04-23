package com.shubhangiagarwal.loadoptimizer.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.time.LocalDate;

@Data
public class OrderDto {

    @NotBlank(message = "Order ID must not be blank")
    private String id;

    // storing money as cents (long) so we never lose precision
    // e.g. 250000 means $2500.00 — never use float/double for money!
    @Positive(message = "Payout must be a positive value in cents")
    private long payoutCents;

    @Positive(message = "Weight must be a positive value")
    private long weightLbs;

    @Positive(message = "Volume must be a positive value")
    private long volumeCuft;

    @NotBlank(message = "Origin city is required")
    private String origin;

    @NotBlank(message = "Destination city is required")
    private String destination;

    @NotNull(message = "Pickup date is required")
    private LocalDate pickupDate;

    @NotNull(message = "Delivery date is required")
    private LocalDate deliveryDate;

    // need explicit @JsonProperty here because Lombok generates isHazmat()
    // and Jackson would serialize it as "hazmat" instead of "is_hazmat"
    @JsonProperty("is_hazmat")
    private boolean hazmat;
}

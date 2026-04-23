package com.shubhangiagarwal.loadoptimizer.controller;

import com.shubhangiagarwal.loadoptimizer.dto.OptimizeRequest;
import com.shubhangiagarwal.loadoptimizer.dto.OptimizeResponse;
import com.shubhangiagarwal.loadoptimizer.service.LoadOptimizerService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/load-optimizer")
public class LoadOptimizerController {

    // 22 is the max we can handle with bitmask in under 800ms
    private static final int MAX_ORDERS = 22;

    private final LoadOptimizerService optimizerService;

    public LoadOptimizerController(LoadOptimizerService optimizerService) {
        this.optimizerService = optimizerService;
    }

    /**
     * POST /api/v1/load-optimizer/optimize
     * Main endpoint — takes truck + orders, returns best combination.
     */
    @PostMapping("/optimize")
    public ResponseEntity<?> optimize(@RequestBody @Valid OptimizeRequest request) {
        // reject early if too many orders — no point starting the algorithm
        if (request.getOrders() != null && request.getOrders().size() > MAX_ORDERS) {
            return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                .body(Map.of(
                    "status", 413,
                    "error", "Too many orders — maximum allowed is " + MAX_ORDERS
                ));
        }

        OptimizeResponse response = optimizerService.optimize(request);
        return ResponseEntity.ok(response);
    }

    // simple health check so Docker/k8s knows the service is alive
    @GetMapping("/healthz")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of("status", "UP"));
    }
}

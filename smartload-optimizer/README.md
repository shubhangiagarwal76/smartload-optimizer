# SmartLoad Optimization API

A REST API that finds the best combination of freight orders to load onto a truck — maximising carrier payout while staying within weight and volume limits.

Built with Java 21 + Spring Boot 3.2.

---

## My Approach

The core problem is essentially a 0/1 knapsack: pick a subset of orders that fits in the truck and maximises revenue. With at most 22 orders, I went with **bitmask enumeration** — iterate through all 2^n subsets, check each one against weight/volume constraints, keep the best.

For n=22 that's ~4 million subsets. Java handles this in well under 800ms, so no need for anything fancier.

Before running the search, I group orders by `(origin, destination, is_hazmat)`. This enforces two rules at once:
- Orders going to different destinations can't be on the same truck
- Hazmat and non-hazmat orders can't be mixed

The search runs independently per group, then I pick the globally best result.

One thing I was careful about: **money is always `long` (integer cents), never `float` or `double`**. Floating point arithmetic loses precision with large numbers and that's not acceptable for financial data.

---

## How to Run

### With Docker
```bash
git clone <your-repo-url>
cd smartload-optimizer
docker compose up --build
```

### Without Docker (Java + Maven)
```bash
git clone <your-repo-url>
cd smartload-optimizer
mvn spring-boot:run
```

Service starts on **http://localhost:8080**

---

## Health Check

```bash
curl http://localhost:8080/api/v1/load-optimizer/healthz
# {"status":"UP"}
```

---

## Example Request

```bash
curl -X POST http://localhost:8080/api/v1/load-optimizer/optimize \
  -H "Content-Type: application/json" \
  -d @sample-request.json
```

### Expected Response

```json
{
  "truck_id": "truck-123",
  "selected_order_ids": ["ord-001", "ord-002"],
  "total_payout_cents": 430000,
  "total_weight_lbs": 30000,
  "total_volume_cuft": 2100,
  "utilization_weight_percent": 68.18,
  "utilization_volume_percent": 70.0
}
```

Note: `ord-003` is excluded even though it has the highest payout ($3,200) because it's hazmat and can't be mixed with the other two non-hazmat orders.

---

## API Reference

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/v1/load-optimizer/optimize` | Find optimal order combination |
| GET | `/api/v1/load-optimizer/healthz` | Health check |

### HTTP Status Codes

| Code | When |
|------|------|
| 200 | Success |
| 400 | Missing/invalid fields, or pickup date after delivery date |
| 413 | More than 22 orders submitted |
| 500 | Unexpected error |

---

## Project Structure

```
src/main/java/com/shubhangiagarwal/loadoptimizer/
├── LoadOptimizerApplication.java       # entry point
├── controller/
│   └── LoadOptimizerController.java    # REST endpoints
├── dto/
│   ├── TruckDto.java                   # truck capacity input
│   ├── OrderDto.java                   # single order input
│   ├── OptimizeRequest.java            # full request wrapper
│   └── OptimizeResponse.java           # response shape
├── service/
│   └── LoadOptimizerService.java       # bitmask algorithm lives here
└── exception/
    └── GlobalExceptionHandler.java     # maps exceptions to HTTP codes
```

---

## Tech Stack

- Java 21
- Spring Boot 3.2
- Maven
- Docker (multi-stage build)

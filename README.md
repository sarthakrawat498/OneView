# OneView Operations Brief

A compact morning dashboard for an operations lead responsible for eight services. It emphasizes rapid scanning and explainable changes rather than asking the user to interpret charts.

## Run it

Prerequisites:

- JDK 21
- Node.js 22 or newer

Windows:

```bat
run.bat
```

macOS/Linux:

```sh
./run.sh
```

The scripts install locked dependencies and start both processes:

- React/Vite UI: <http://localhost:5173>
- Spring Boot API: <http://localhost:8079>
- Health check: <http://localhost:8079/actuator/health>

Stop either process with `Ctrl+C`; `concurrently` stops the other one as well.

## What the page answers

Each service card shows three decision-oriented measurements for the latest comparison window within the selected range:

1. Weighted error rate
2. Average reported daily p95 latency
3. Cost per 1,000 requests

Request volume and reporting coverage appear as supporting context. The page names the first service that needs attention and explains which measurement changed. Service and date-range selections are sent to the API; the browser never downloads and re-aggregates raw usage records.

There are intentionally no charts. The intended user has ten minutes each morning, so direct comparisons such as “error rate is up 221%” are faster to act on than a trend line.

## API

### Service metadata

```http
GET /api/v1/services
```

Returns the eight canonical service identifiers and available date boundaries.

### Dashboard projection

```http
GET /api/v1/dashboard?from=2026-10-01&to=2026-10-30&service=search
```

All query parameters are optional. Dates are inclusive ISO-8601 dates. `service` must be an exact canonical identifier. The response contains only the selected cards, comparison periods, explainable status reasons, and data-quality summary—not the full raw file.

Invalid ranges and services return an RFC 9457-style `ProblemDetail` response with HTTP 400.

## Comparison rules

Each service is compared with itself, never with a different workload:

- For a selection of at least 14 days, the latest seven days are compared with the preceding seven.
- For 4–13 days, two equal adjacent windows are used.
- Fewer than four selected days produces `INSUFFICIENT_DATA`.
- Error rate is weighted: `sum(errors) / sum(requests)`.
- Daily p95 values are averaged only for the period-to-period comparison. This is labeled “average reported daily p95”; it is not presented as a statistically aggregated period p95.
- Cost is normalized per 1,000 requests so lower traffic does not look like a cost-efficiency improvement.
- Coverage is included so a missing day cannot silently look like reduced traffic or spend.

The initial explainable thresholds are centralized in `DashboardService`:

| Measurement | Material relative change | Minimum absolute change |
|---|---:|---:|
| Error rate | 25% | 0.10 percentage points |
| Reported daily p95 | 20% | 50 ms |
| Cost / 1K requests | 20% | none |

The labels describe trends, not SLO compliance. Without service-specific SLOs, the application does not claim that a service is objectively healthy.

## Data handling

The source contains 241 rows. The ingestion pipeline accepts 239 and reports three handled issues:

- One exact `payments-api` duplicate on 2026-10-12 is excluded.
- Noncanonical `Payments-API` on 2026-10-19 is quarantined. Its identity is not guessed or silently rewritten.
- A negative `search` cost on 2026-10-09 is excluded only from cost calculations; the rest of that row remains usable.
- Two missing p95 values remain unknown and are excluded only from latency calculations. Missing values are never converted to zero.

The original JSON is preserved unchanged. A production ingestion system would retain quarantined rows in durable storage and route them to an upstream data owner. A confirmed correction would be a versioned, auditable mapping—not a value-based heuristic.

## Tests

Run both suites:

```bat
npm test
```

On macOS/Linux:

```sh
npm run test:unix
```

Backend tests cover:

- Exact versus conflicting duplicates
- Canonical-service quarantine
- Missing p95 and invalid cost behavior
- Weighted aggregation and coverage
- Real-file ingestion and issue counts
- Filter mapping and structured HTTP 400 responses

Frontend tests cover accessible status rendering, the three card measurements, and service-card filtering. The frontend also passes a strict TypeScript production build.

## Structure

```text
src/main/java/              Spring Boot API, ingestion and aggregation
src/test/java/              JUnit, AssertJ and Mockito tests
frontend/src/               React/TypeScript interface
service-usage.json          Original supplied dataset
run.bat / run.sh            One-command development launchers
```

The Spring Boot data store is immutable after startup. Selection, projection, validation, aggregation, and trend classification happen on the backend. Vite proxies `/api` during development; explicit CORS is restricted to the configured `ONEVIEW_UI_ORIGIN` (default `http://localhost:5173`).

The backend uses Spring Boot 4.0.10 and compiles to Java 21 bytecode. This Spring Boot release officially supports Java 17 through 27; Java 21 is the project baseline.

## What I would change next

Next, I would make the dashboard update with new usage data instead of loading a fixed file only at startup. One option is Kafka: services send usage events to it, and the backend reads them, checks the data, and saves good records so the dashboard can show recent numbers. Bad records would be kept aside for someone to review. I would also keep a way to load older files for recovery.

Kafka can do this, but it adds more pieces to run and maintain. I would use it if we had lots of events, several systems needed the same data, or we needed to replay old events. For a small system, a scheduled file import or a managed queue could be enough. I would first ask how quickly the dashboard needs to update and how much data it must handle, then choose the simplest option that meets those needs. I would also tune the alert limits with the operations team so they match each service's targets and budget.

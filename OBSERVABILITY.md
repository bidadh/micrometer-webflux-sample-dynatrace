# Dynatrace Observability

This branch sends telemetry to Dynatrace instead of running the local Grafana
LGTM stack.

The local runtime still includes the app services, MongoDB, Mongo Express,
Kafka, and Kafka UI. Observability is handled by an OpenTelemetry Collector
gateway.

## Local URLs

- Todo API: <http://localhost:8081/api/todos>
- Delay API: <http://localhost:8085/api/delay/random>
- Todo consumer actuator: <http://localhost:8084/actuator/health>
- Kafka UI: <http://localhost:8083>
- Mongo Express: <http://localhost:8082>

Dynatrace is the UI and backend for traces, metrics, and logs.

## Required Dynatrace Values

Create a Dynatrace access token with these scopes:

- `openTelemetryTrace.ingest`
- `metrics.ingest`
- `logs.ingest`

Create a local `.env` file from the example:

```bash
cp .env.dynatrace.example .env
```

Set:

```bash
DT_OTLP_ENDPOINT=https://your-environment-id.live.dynatrace.com/api/v2/otlp
DT_API_TOKEN=dt0c01.your-token
```

For an Environment ActiveGate, use the ActiveGate OTLP base URL instead of the
SaaS URL.

Do not commit `.env`.

## How Telemetry Reaches Dynatrace

The flow is:

```text
Spring Boot app/delay-api/todo-consumer
  -> OTLP traces and metrics over HTTP
  -> OpenTelemetry Collector
  -> Dynatrace OTLP ingest

Spring Boot app/delay-api/todo-consumer
  -> writes logs to /app/logs/*.log with traceId/spanId in each log line
  -> OpenTelemetry Collector filelog receiver parses traceId/spanId
  -> sends logs to Dynatrace OTLP ingest
```

The collector config lives at:

```text
docker/otel/dynatrace-collector.yaml
```

## Spring Boot Configuration

Dependencies in `build.gradle.kts` provide:

- Spring Boot Actuator
- Micrometer OTLP registry
- Micrometer tracing bridge for OpenTelemetry
- OpenTelemetry OTLP trace exporter
- Micrometer context propagation
- Reactor Micrometer integration
- Kafka and reactive MongoDB instrumentation through Spring/Micrometer

`src/main/resources/application.yaml` enables:

- annotation observations with `@Observed`, `@Timed`, and `@Counted`
- W3C trace propagation
- 100% trace sampling for the demo
- OTLP metrics export with delta temporality
- Kafka observations
- Reactor context propagation
- trace/span IDs in log correlation fields

The container runtime overrides the OTLP endpoints:

```yaml
MANAGEMENT_OTLP_TRACING_ENDPOINT: http://otel-collector:4318/v1/traces
MANAGEMENT_OTLP_METRICS_EXPORT_URL: http://otel-collector:4318/v1/metrics
MANAGEMENT_OTLP_METRICS_EXPORT_AGGREGATION_TEMPORALITY: delta
```

Each Spring service also writes a file log:

```yaml
LOGGING_FILE_NAME: /app/logs/app.log
LOGGING_FILE_NAME: /app/logs/delay-api.log
LOGGING_FILE_NAME: /app/logs/todo-consumer.log
```

Those files are mounted into the collector as read-only input for log export.

## OpenTelemetry Collector

The collector has two receivers:

- `otlp`: receives traces and metrics from Spring Boot on `4317` and `4318`.
- `file_log`: reads Spring Boot log files and parses trace/span IDs.

It has one exporter:

- `otlp_http/dynatrace`: sends traces, metrics, and logs to
  `${DT_OTLP_ENDPOINT}` with `Authorization: Api-Token ${DT_API_TOKEN}`.

This keeps the Dynatrace token in one collector service instead of repeating it
across every application container.

## Run

```bash
docker compose up -d --build
```

Then create traffic:

```bash
BASE=http://localhost:8081

curl -X POST "$BASE/api/todos" \
  -H 'Content-Type: application/json' \
  -d '{"title":"Dynatrace tracing","description":"OTLP via collector"}'

curl "$BASE/api/todos"
```

In Dynatrace, search by service names:

- `micrometer-webflux-sample`
- `delay-api`
- `todo-consumer`

Logs should correlate to traces through the parsed `trace_id` and `span_id`
from the Spring log pattern.

## Useful Checks

Check containers:

```bash
docker compose ps
```

Check collector logs:

```bash
docker compose logs -f otel-collector
```

## Agent vs Direct Export

This branch uses an agent/gateway collector for Dynatrace. That is the better
shape for many services because it centralizes:

- Dynatrace token handling
- batching and retries
- trace, metric, and log forwarding
- log parsing
- enrichment such as `deployment.environment`
- future filtering or redaction

For a single service, direct OTLP export from the app can be simpler. For many
Spring Boot apps, databases, Kafka, and other services, the collector-gateway
pattern is easier to operate.

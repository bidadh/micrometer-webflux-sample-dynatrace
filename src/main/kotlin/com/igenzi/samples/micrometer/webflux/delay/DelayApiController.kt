package com.igenzi.samples.micrometer.webflux.delay

import com.igenzi.samples.micrometer.webflux.todo.TraceMetadata
import io.micrometer.core.annotation.Counted
import io.micrometer.core.annotation.Timed
import io.micrometer.observation.ObservationRegistry
import io.micrometer.observation.annotation.Observed
import io.micrometer.tracing.annotation.NewSpan
import io.micrometer.tracing.annotation.SpanTag
import java.time.Duration
import java.time.Instant
import java.util.concurrent.ThreadLocalRandom
import org.slf4j.LoggerFactory
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import reactor.core.observability.micrometer.Micrometer
import reactor.core.publisher.Mono

@RestController
@RequestMapping("/api/delay")
class DelayApiController(
  private val properties: DelayApiProperties,
  private val traceMetadata: TraceMetadata,
  private val observationRegistry: ObservationRegistry,
) {

  private val logger = LoggerFactory.getLogger(javaClass)

  @GetMapping("/random")
  @Observed(
    name = "delay.api.random",
    contextualName = "delay-api#random",
    lowCardinalityKeyValues = ["component", "delay-api"],
  )
  @NewSpan(name = "delay.api.random")
  @Timed(value = "delay.api.random.timed", extraTags = ["component", "delay-api"])
  @Counted(value = "delay.api.random.counted", extraTags = ["component", "delay-api"])
  fun randomDelay(
    @SpanTag("todo.operation")
    @RequestParam(defaultValue = "unknown")
    operation: String,
    @SpanTag("todo.id")
    @RequestParam(required = false)
    todoId: String?,
  ): Mono<DelayApiResponse> {
    val delayMs = randomDelayMs()
    val requestedAt = Instant.now()
    val startTrace = traceMetadata.current()

    logger.info(
      "Delay API received operation={} todoId={} delayMs={} traceId={} spanId={}",
      operation,
      todoId,
      delayMs,
      startTrace.traceId,
      startTrace.spanId,
    )

    return Mono
      .delay(Duration.ofMillis(delayMs))
      .map {
        val completedTrace = traceMetadata.current()
        logger.info(
          "Delay API completed operation={} todoId={} delayMs={} traceId={} spanId={}",
          operation,
          todoId,
          delayMs,
          completedTrace.traceId,
          completedTrace.spanId,
        )
        DelayApiResponse(
          operation = operation,
          todoId = todoId,
          delayMs = delayMs,
          reference = "delay-api:$operation:$delayMs",
          requestedAt = requestedAt,
          completedAt = Instant.now(),
          trace = completedTrace,
        )
      }
      .name("delay.api.random.reactive")
      .tag("component", "delay-api")
      .tag("todo.operation", operation)
      .tap(Micrometer.observation(observationRegistry))
  }

  private fun randomDelayMs(): Long {
    val min = properties.delayMin.toMillis().coerceAtLeast(0)
    val max = properties.delayMax.toMillis().coerceAtLeast(min)
    if (min == max) {
      return min
    }
    return ThreadLocalRandom.current().nextLong(min, max + 1)
  }
}

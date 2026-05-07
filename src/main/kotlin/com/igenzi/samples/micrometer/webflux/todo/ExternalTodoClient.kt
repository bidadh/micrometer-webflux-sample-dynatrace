package com.igenzi.samples.micrometer.webflux.todo

import com.fasterxml.jackson.databind.JsonNode
import io.micrometer.core.annotation.Counted
import io.micrometer.core.annotation.Timed
import io.micrometer.observation.ObservationRegistry
import io.micrometer.observation.annotation.Observed
import io.micrometer.tracing.annotation.NewSpan
import io.micrometer.tracing.annotation.SpanTag
import java.util.UUID
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.stereotype.Component
import org.springframework.web.reactive.function.client.WebClient
import reactor.core.observability.micrometer.Micrometer
import reactor.core.publisher.Mono

@Component
class ExternalTodoClient(
  @Qualifier("todoExternalWebClient")
  private val webClient: WebClient,
  private val properties: TodoExternalApiProperties,
  private val observationRegistry: ObservationRegistry,
) {

  private val logger = LoggerFactory.getLogger(javaClass)

  @Observed(
    name = "todo.external.call",
    contextualName = "todo-external#call",
    lowCardinalityKeyValues = ["component", "external-api"],
  )
  @NewSpan(name = "todo.external-api")
  @Timed(value = "todo.external.call.timed", extraTags = ["component", "external-api"])
  @Counted(value = "todo.external.call.counted", extraTags = ["component", "external-api"])
  fun call(
    @SpanTag("todo.operation") operation: TodoOperation,
    @SpanTag("todo.id") todoId: String? = null,
  ): Mono<ExternalTodoResult> {
    val call = if (properties.enabled) {
      callPublicDelayApi(operation, todoId)
    } else {
      delayedFallback(operation, "disabled")
    }

    return call
      .onErrorResume { failure ->
        logger.warn("Falling back after external todo API failure", failure)
        delayedFallback(operation, "fallback")
      }
      .name("todo.external")
      .tag("todo.operation", operation.value)
      .tap(Micrometer.observation(observationRegistry))
  }

  private fun callPublicDelayApi(
    operation: TodoOperation,
    todoId: String?,
  ): Mono<ExternalTodoResult> {
    return webClient
      .get()
      .uri { uriBuilder ->
        val builder = uriBuilder
          .path(properties.delayPath)
          .queryParam("operation", operation.value)
        todoId?.let { builder.queryParam("todoId", it) }
        builder.build()
      }
      .retrieve()
      .bodyToMono(JsonNode::class.java)
      .timeout(properties.timeout)
      .map { body ->
        ExternalTodoResult(
          source = body.path("source").asText("external-api"),
          operation = operation.value,
          reference = body.path("reference")
            .asText(body.path("url").asText("external-api:${operation.value}")),
        )
      }
  }

  private fun delayedFallback(operation: TodoOperation, source: String): Mono<ExternalTodoResult> {
    return Mono
      .delay(properties.fallbackDelay)
      .map {
        ExternalTodoResult(
          source = source,
          operation = operation.value,
          reference = "$source:${operation.value}:${UUID.randomUUID()}",
        )
      }
  }
}

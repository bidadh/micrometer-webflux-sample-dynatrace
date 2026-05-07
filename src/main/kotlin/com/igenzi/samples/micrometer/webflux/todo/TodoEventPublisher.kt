package com.igenzi.samples.micrometer.webflux.todo

import com.fasterxml.jackson.databind.ObjectMapper
import io.micrometer.core.annotation.Counted
import io.micrometer.core.annotation.Timed
import io.micrometer.observation.ObservationRegistry
import io.micrometer.observation.annotation.Observed
import io.micrometer.tracing.annotation.NewSpan
import org.slf4j.LoggerFactory
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.stereotype.Component
import reactor.core.observability.micrometer.Micrometer
import reactor.core.publisher.Mono

@Component
class TodoEventPublisher(
  private val kafkaTemplate: KafkaTemplate<String, String>,
  private val objectMapper: ObjectMapper,
  private val properties: TodoEventsProperties,
  private val observationRegistry: ObservationRegistry,
) {

  private val logger = LoggerFactory.getLogger(javaClass)

  @Observed(
    name = "todo.kafka.publish",
    contextualName = "todo-kafka#publish",
    lowCardinalityKeyValues = ["component", "kafka"],
  )
  @NewSpan(name = "todo.kafka.publish")
  @Timed(value = "todo.kafka.publish.timed", extraTags = ["component", "kafka"])
  @Counted(value = "todo.kafka.publish.counted", extraTags = ["component", "kafka"])
  fun publish(event: TodoEvent): Mono<Void> {
    if (!properties.enabled) {
      return Mono.empty()
    }

    return Mono.defer {
      val payload = objectMapper.writeValueAsString(event)
      Mono.fromFuture(kafkaTemplate.send(properties.topic, event.todoId, payload))
    }
      .name("todo.kafka.publish.reactive")
      .tag("todo.event.type", event.type)
      .tag("messaging.destination.name", properties.topic)
      .tap(Micrometer.observation(observationRegistry))
      .doOnError { failure ->
        logger.warn("Unable to publish todo event ${event.type} for ${event.todoId}", failure)
      }
      .onErrorResume { Mono.empty() }
      .then()
  }
}

package com.igenzi.samples.micrometer.webflux.todo

import com.fasterxml.jackson.databind.ObjectMapper
import io.micrometer.core.annotation.Counted
import io.micrometer.core.annotation.Timed
import io.micrometer.observation.annotation.Observed
import io.micrometer.tracing.annotation.NewSpan
import java.util.concurrent.ThreadLocalRandom
import org.apache.kafka.clients.consumer.ConsumerRecord
import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.kafka.annotation.KafkaListener
import org.springframework.stereotype.Component

@Component
@ConditionalOnProperty(prefix = "todo.consumer", name = ["enabled"], havingValue = "true")
class TodoEventConsumer(
  private val objectMapper: ObjectMapper,
  private val properties: TodoConsumerProperties,
  private val traceMetadata: TraceMetadata,
) {

  private val logger = LoggerFactory.getLogger(javaClass)

  @KafkaListener(
    topics = ["\${todo.events.topic}"],
    groupId = "\${todo.consumer.group-id}",
  )
  @Observed(
    name = "todo.consumer.process",
    contextualName = "todo-consumer#process",
    lowCardinalityKeyValues = ["component", "todo-consumer"],
  )
  @NewSpan(name = "todo.consumer.process")
  @Timed(value = "todo.consumer.process.timed", extraTags = ["component", "todo-consumer"])
  @Counted(value = "todo.consumer.process.counted", extraTags = ["component", "todo-consumer"])
  fun consume(record: ConsumerRecord<String, String>) {
    val delayMs = randomDelayMs()
    val receivedTrace = traceMetadata.current()
    val event = objectMapper.readValue(record.value(), TodoEvent::class.java)

    logger.info(
      "Consumer received type={} todoId={} partition={} offset={} delayMs={} traceId={} spanId={}",
      event.type,
      event.todoId,
      record.partition(),
      record.offset(),
      delayMs,
      receivedTrace.traceId,
      receivedTrace.spanId,
    )

    Thread.sleep(delayMs)

    val completedTrace = traceMetadata.current()
    logger.info(
      "Consumer completed type={} todoId={} traceId={} spanId={}",
      event.type,
      event.todoId,
      completedTrace.traceId,
      completedTrace.spanId,
    )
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

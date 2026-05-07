package com.igenzi.samples.micrometer.webflux.todo

import java.time.Duration
import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties("todo.external-api")
data class TodoExternalApiProperties(
  val enabled: Boolean = true,
  val baseUrl: String = "https://httpbin.org",
  val delayPath: String = "/delay/1",
  val timeout: Duration = Duration.ofSeconds(3),
  val fallbackDelay: Duration = Duration.ofMillis(250),
)

@ConfigurationProperties("todo.events")
data class TodoEventsProperties(
  val enabled: Boolean = true,
  val topic: String = "todo.events",
)

@ConfigurationProperties("todo.consumer")
data class TodoConsumerProperties(
  val enabled: Boolean = false,
  val groupId: String = "todo-observer",
  val delayMin: Duration = Duration.ofMillis(75),
  val delayMax: Duration = Duration.ofMillis(350),
)

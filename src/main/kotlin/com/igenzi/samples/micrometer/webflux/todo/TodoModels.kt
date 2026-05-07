package com.igenzi.samples.micrometer.webflux.todo

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import java.time.Instant
import org.springframework.data.annotation.Id
import org.springframework.data.mongodb.core.mapping.Document

@Document("todos")
data class TodoDocument(
  @Id
  val id: String? = null,
  val title: String,
  val description: String? = null,
  val completed: Boolean = false,
  val externalReference: String? = null,
  val createdAt: Instant,
  val updatedAt: Instant,
)

data class CreateTodoRequest(
  @field:NotBlank
  @field:Size(max = 200)
  val title: String,
  @field:Size(max = 1000)
  val description: String? = null,
)

data class UpdateTodoRequest(
  @field:Size(min = 1, max = 200)
  val title: String? = null,
  @field:Size(max = 1000)
  val description: String? = null,
  val completed: Boolean? = null,
)

data class TodoResponse(
  val id: String,
  val title: String,
  val description: String?,
  val completed: Boolean,
  val externalReference: String?,
  val createdAt: Instant,
  val updatedAt: Instant,
  val trace: TraceSnapshot,
)

data class TraceSnapshot(
  val traceId: String?,
  val spanId: String?,
)

data class TodoEvent(
  val type: String,
  val todoId: String,
  val title: String,
  val completed: Boolean,
  val occurredAt: Instant,
)

data class ExternalTodoResult(
  val source: String,
  val operation: String,
  val reference: String,
)

enum class TodoOperation(val value: String) {
  CREATE("create"),
  GET("get"),
  LIST("list"),
  UPDATE("update"),
}

data class ErrorResponse(
  val message: String,
  val errors: List<String> = emptyList(),
)

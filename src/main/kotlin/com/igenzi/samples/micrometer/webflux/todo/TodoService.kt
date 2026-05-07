package com.igenzi.samples.micrometer.webflux.todo

import io.micrometer.core.annotation.Counted
import io.micrometer.core.annotation.Timed
import io.micrometer.observation.ObservationRegistry
import io.micrometer.observation.annotation.Observed
import io.micrometer.tracing.annotation.NewSpan
import io.micrometer.tracing.annotation.SpanTag
import java.time.Instant
import org.springframework.stereotype.Service
import reactor.core.observability.micrometer.Micrometer
import reactor.core.publisher.Flux
import reactor.core.publisher.Mono

@Service
class TodoService(
  private val repository: TodoRepository,
  private val externalTodoClient: ExternalTodoClient,
  private val eventPublisher: TodoEventPublisher,
  private val traceMetadata: TraceMetadata,
  private val observationRegistry: ObservationRegistry,
) {

  @Observed(
    name = "todo.service.create",
    contextualName = "todo-service#create",
    lowCardinalityKeyValues = ["todo.operation", "create"],
  )
  @NewSpan(name = "todo.create")
  @Timed(value = "todo.service.create.timed", extraTags = ["todo.operation", "create"])
  @Counted(value = "todo.service.create.counted", extraTags = ["todo.operation", "create"])
  fun create(request: CreateTodoRequest): Mono<TodoResponse> {
    return externalTodoClient
      .call(TodoOperation.CREATE)
      .flatMap { externalResult ->
        val now = Instant.now()
        repository.save(
          TodoDocument(
            title = request.title.trim(),
            description = request.description.normalized(),
            externalReference = externalResult.reference,
            createdAt = now,
            updatedAt = now,
          ),
        )
      }
      .flatMap { saved ->
        eventPublisher.publish(saved.toEvent("todo.created")).thenReturn(saved)
      }
      .observeTodo("todo.create", TodoOperation.CREATE)
      .map { it.toResponse(traceMetadata.current()) }
  }

  @Observed(
    name = "todo.service.list",
    contextualName = "todo-service#list",
    lowCardinalityKeyValues = ["todo.operation", "list"],
  )
  @NewSpan(name = "todo.list")
  @Timed(value = "todo.service.list.timed", extraTags = ["todo.operation", "list"])
  @Counted(value = "todo.service.list.counted", extraTags = ["todo.operation", "list"])
  fun findAll(): Flux<TodoResponse> {
    return externalTodoClient
      .call(TodoOperation.LIST)
      .thenMany(repository.findAll())
      .observeTodo("todo.list", TodoOperation.LIST)
      .map { it.toResponse(traceMetadata.current()) }
  }

  @Observed(
    name = "todo.service.get",
    contextualName = "todo-service#get",
    lowCardinalityKeyValues = ["todo.operation", "get"],
  )
  @NewSpan(name = "todo.get")
  @Timed(value = "todo.service.get.timed", extraTags = ["todo.operation", "get"])
  @Counted(value = "todo.service.get.counted", extraTags = ["todo.operation", "get"])
  fun findById(@SpanTag("todo.id") id: String): Mono<TodoResponse> {
    return externalTodoClient
      .call(TodoOperation.GET, id)
      .then(repository.findById(id).switchIfEmpty(notFound(id)))
      .observeTodo("todo.get", TodoOperation.GET)
      .map { it.toResponse(traceMetadata.current()) }
  }

  @Observed(
    name = "todo.service.update",
    contextualName = "todo-service#update",
    lowCardinalityKeyValues = ["todo.operation", "update"],
  )
  @NewSpan(name = "todo.update")
  @Timed(value = "todo.service.update.timed", extraTags = ["todo.operation", "update"])
  @Counted(value = "todo.service.update.counted", extraTags = ["todo.operation", "update"])
  fun update(
    @SpanTag("todo.id") id: String,
    request: UpdateTodoRequest,
  ): Mono<TodoResponse> {
    return validateUpdate(request)
      .then(externalTodoClient.call(TodoOperation.UPDATE, id))
      .then(repository.findById(id).switchIfEmpty(notFound(id)))
      .map { existing ->
        existing.copy(
          title = request.title?.trim() ?: existing.title,
          description = request.description?.trim() ?: existing.description,
          completed = request.completed ?: existing.completed,
          updatedAt = Instant.now(),
        )
      }
      .flatMap(repository::save)
      .flatMap { saved ->
        eventPublisher.publish(saved.toEvent("todo.updated")).thenReturn(saved)
      }
      .observeTodo("todo.update", TodoOperation.UPDATE)
      .map { it.toResponse(traceMetadata.current()) }
  }

  private fun validateUpdate(request: UpdateTodoRequest): Mono<Void> {
    if (request.title == null && request.description == null && request.completed == null) {
      return Mono.error(IllegalArgumentException("At least one todo field must be supplied"))
    }
    return Mono.empty()
  }

  private fun notFound(id: String): Mono<TodoDocument> {
    return Mono.error(TodoNotFoundException(id))
  }

  private fun <T> Mono<T>.observeTodo(name: String, operation: TodoOperation): Mono<T> {
    return this
      .name(name)
      .tag("todo.operation", operation.value)
      .tap(Micrometer.observation(observationRegistry))
  }

  private fun <T> Flux<T>.observeTodo(name: String, operation: TodoOperation): Flux<T> {
    return this
      .name(name)
      .tag("todo.operation", operation.value)
      .tap(Micrometer.observation(observationRegistry))
  }

  private fun TodoDocument.toEvent(type: String): TodoEvent {
    return TodoEvent(
      type = type,
      todoId = requireNotNull(id),
      title = title,
      completed = completed,
      occurredAt = Instant.now(),
    )
  }

  private fun TodoDocument.toResponse(trace: TraceSnapshot): TodoResponse {
    return TodoResponse(
      id = requireNotNull(id),
      title = title,
      description = description,
      completed = completed,
      externalReference = externalReference,
      createdAt = createdAt,
      updatedAt = updatedAt,
      trace = trace,
    )
  }

  private fun String?.normalized(): String? {
    return this?.trim()?.takeIf { it.isNotBlank() }
  }
}

class TodoNotFoundException(id: String) : RuntimeException("Todo $id was not found")

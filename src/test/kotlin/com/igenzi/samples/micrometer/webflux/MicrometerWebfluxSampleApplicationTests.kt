package com.igenzi.samples.micrometer.webflux

import com.igenzi.samples.micrometer.webflux.todo.CreateTodoRequest
import com.igenzi.samples.micrometer.webflux.todo.TraceSnapshot
import com.igenzi.samples.micrometer.webflux.todo.TodoController
import com.igenzi.samples.micrometer.webflux.todo.TodoErrorHandler
import com.igenzi.samples.micrometer.webflux.todo.TodoNotFoundException
import com.igenzi.samples.micrometer.webflux.todo.TodoResponse
import com.igenzi.samples.micrometer.webflux.todo.TodoService
import com.igenzi.samples.micrometer.webflux.todo.UpdateTodoRequest
import java.time.Instant
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.test.web.reactive.server.WebTestClient
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.mockito.BDDMockito.given
import reactor.core.publisher.Flux
import reactor.core.publisher.Mono

@Import(TodoErrorHandler::class)
@WebFluxTest(controllers = [TodoController::class])
class MicrometerWebfluxSampleApplicationTests(
  @Autowired private val webTestClient: WebTestClient,
) {

  @MockitoBean
  private lateinit var todoService: TodoService

  @Test
  fun contextLoads() {
  }

  @Test
  fun createsGetsAndUpdatesTodo() {
    val createRequest = CreateTodoRequest(
      title = "Write observability sample",
      description = "WebFlux + Micrometer",
    )
    val updateRequest = UpdateTodoRequest(completed = true)
    val created = todoResponse(
      id = "todo-1",
      title = createRequest.title,
      description = createRequest.description,
      completed = false,
      externalReference = "disabled:create:sample",
    )
    val updated = created.copy(completed = true)

    given(todoService.create(createRequest)).willReturn(Mono.just(created))
    given(todoService.findById(created.id)).willReturn(Mono.just(created))
    given(todoService.update(created.id, updateRequest)).willReturn(Mono.just(updated))

    webTestClient
      .post()
      .uri("/api/todos")
      .contentType(MediaType.APPLICATION_JSON)
      .bodyValue(createRequest)
      .exchange()
      .expectStatus().isCreated
      .expectBody()
      .jsonPath("$.id").isEqualTo(created.id)
      .jsonPath("$.completed").isEqualTo(false)
      .jsonPath("$.externalReference").isEqualTo("disabled:create:sample")

    webTestClient
      .get()
      .uri("/api/todos/{id}", "todo-1")
      .exchange()
      .expectStatus().isOk
      .expectBody()
      .jsonPath("$.id").isEqualTo("todo-1")
      .jsonPath("$.title").isEqualTo("Write observability sample")

    webTestClient
      .patch()
      .uri("/api/todos/{id}", "todo-1")
      .contentType(MediaType.APPLICATION_JSON)
      .bodyValue(updateRequest)
      .exchange()
      .expectStatus().isOk
      .expectBody()
      .jsonPath("$.completed").isEqualTo(true)
  }

  @Test
  fun listsTodos() {
    val response = todoResponse(id = "todo-1", title = "One")

    given(todoService.findAll()).willReturn(Flux.just(response))

    webTestClient
      .get()
      .uri("/api/todos")
      .exchange()
      .expectStatus().isOk
      .expectBody()
      .jsonPath("$[0].id").isEqualTo("todo-1")
      .jsonPath("$[0].title").isEqualTo("One")
  }

  @Test
  fun returnsNotFoundForMissingTodo() {
    given(todoService.findById("missing")).willReturn(Mono.error(TodoNotFoundException("missing")))

    webTestClient
      .get()
      .uri("/api/todos/{id}", "missing")
      .exchange()
      .expectStatus().isNotFound
      .expectBody()
      .jsonPath("$.message").isEqualTo("Todo missing was not found")
  }

  private fun todoResponse(
    id: String,
    title: String,
    description: String? = null,
    completed: Boolean = false,
    externalReference: String? = null,
  ): TodoResponse {
    val now = Instant.parse("2026-05-05T00:00:00Z")
    return TodoResponse(
      id = id,
      title = title,
      description = description,
      completed = completed,
      externalReference = externalReference,
      createdAt = now,
      updatedAt = now,
      trace = TraceSnapshot(traceId = "trace-id", spanId = "span-id"),
    )
  }
}

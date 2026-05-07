package com.igenzi.samples.micrometer.webflux.todo

import io.micrometer.core.annotation.Counted
import io.micrometer.core.annotation.Timed
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import reactor.core.publisher.Flux
import reactor.core.publisher.Mono

@Validated
@RestController
@RequestMapping("/api/todos")
class TodoController(private val todoService: TodoService) {

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  @Timed(value = "todo.controller.create", extraTags = ["endpoint", "create"])
  @Counted(value = "todo.controller.create.count", extraTags = ["endpoint", "create"])
  fun create(@Valid @RequestBody request: CreateTodoRequest): Mono<TodoResponse> {
    return todoService.create(request)
  }

  @GetMapping
  @Timed(value = "todo.controller.list", extraTags = ["endpoint", "list"])
  @Counted(value = "todo.controller.list.count", extraTags = ["endpoint", "list"])
  fun findAll(): Flux<TodoResponse> {
    return todoService.findAll()
  }

  @GetMapping("/{id}")
  @Timed(value = "todo.controller.get", extraTags = ["endpoint", "get"])
  @Counted(value = "todo.controller.get.count", extraTags = ["endpoint", "get"])
  fun findById(@PathVariable id: String): Mono<TodoResponse> {
    return todoService.findById(id)
  }

  @PatchMapping("/{id}")
  @Timed(value = "todo.controller.update", extraTags = ["endpoint", "update"])
  @Counted(value = "todo.controller.update.count", extraTags = ["endpoint", "update"])
  fun update(
    @PathVariable id: String,
    @Valid @RequestBody request: UpdateTodoRequest,
  ): Mono<TodoResponse> {
    return todoService.update(id, request)
  }
}

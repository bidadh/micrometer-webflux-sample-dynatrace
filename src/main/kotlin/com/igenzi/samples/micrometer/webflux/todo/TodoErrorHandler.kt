package com.igenzi.samples.micrometer.webflux.todo

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.support.WebExchangeBindException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

@RestControllerAdvice
class TodoErrorHandler {

  @ExceptionHandler(TodoNotFoundException::class)
  fun notFound(exception: TodoNotFoundException): ResponseEntity<ErrorResponse> {
    return ResponseEntity
      .status(HttpStatus.NOT_FOUND)
      .body(ErrorResponse(exception.message ?: "Todo was not found"))
  }

  @ExceptionHandler(IllegalArgumentException::class)
  fun badRequest(exception: IllegalArgumentException): ResponseEntity<ErrorResponse> {
    return ResponseEntity
      .badRequest()
      .body(ErrorResponse(exception.message ?: "Invalid todo request"))
  }

  @ExceptionHandler(WebExchangeBindException::class)
  fun validationFailed(exception: WebExchangeBindException): ResponseEntity<ErrorResponse> {
    val errors = exception.fieldErrors.map { fieldError ->
      "${fieldError.field}: ${fieldError.defaultMessage}"
    }
    return ResponseEntity
      .badRequest()
      .body(ErrorResponse("Invalid todo request", errors))
  }
}

package com.igenzi.samples.micrometer.webflux.delay

import com.igenzi.samples.micrometer.webflux.todo.TraceSnapshot
import java.time.Instant

data class DelayApiResponse(
  val source: String = "delay-api",
  val operation: String,
  val todoId: String?,
  val delayMs: Long,
  val reference: String,
  val requestedAt: Instant,
  val completedAt: Instant,
  val trace: TraceSnapshot,
)

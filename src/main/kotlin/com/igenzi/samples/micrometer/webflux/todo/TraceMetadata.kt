package com.igenzi.samples.micrometer.webflux.todo

import io.micrometer.tracing.Tracer
import org.springframework.stereotype.Component

@Component
class TraceMetadata(private val tracer: Tracer) {

  fun current(): TraceSnapshot {
    val context = tracer.currentSpan()?.context()
    return TraceSnapshot(
      traceId = context?.traceId(),
      spanId = context?.spanId(),
    )
  }
}

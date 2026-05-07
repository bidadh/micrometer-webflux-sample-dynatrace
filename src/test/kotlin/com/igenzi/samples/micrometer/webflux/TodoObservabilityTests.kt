package com.igenzi.samples.micrometer.webflux

import com.igenzi.samples.micrometer.webflux.todo.ExternalTodoClient
import com.igenzi.samples.micrometer.webflux.todo.ExternalTodoResult
import com.igenzi.samples.micrometer.webflux.todo.TodoDocument
import com.igenzi.samples.micrometer.webflux.todo.TodoEventPublisher
import com.igenzi.samples.micrometer.webflux.todo.TodoOperation
import com.igenzi.samples.micrometer.webflux.todo.TodoRepository
import com.igenzi.samples.micrometer.webflux.todo.TodoService
import com.igenzi.samples.micrometer.webflux.todo.TraceMetadata
import com.igenzi.samples.micrometer.webflux.todo.TraceSnapshot
import io.micrometer.core.aop.CountedAspect
import io.micrometer.core.aop.TimedAspect
import io.micrometer.core.instrument.MeterRegistry
import io.micrometer.core.instrument.observation.DefaultMeterObservationHandler
import io.micrometer.core.instrument.simple.SimpleMeterRegistry
import io.micrometer.observation.ObservationRegistry
import io.micrometer.observation.aop.ObservedAspect
import java.time.Instant
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.mockito.BDDMockito.given
import org.mockito.Mockito.mock
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.EnableAspectJAutoProxy
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig
import reactor.core.publisher.Flux
import reactor.core.publisher.Mono

@SpringJUnitConfig(TodoObservabilityTests.TestConfig::class)
class TodoObservabilityTests @Autowired constructor(
  private val todoService: TodoService,
  private val meterRegistry: MeterRegistry,
  private val repository: TodoRepository,
  private val externalTodoClient: ExternalTodoClient,
  private val traceMetadata: TraceMetadata,
) {

  @Test
  fun `service annotations and reactive tap record metrics`() {
    val now = Instant.parse("2026-05-05T00:00:00Z")
    val document = TodoDocument(
      id = "todo-1",
      title = "Write observability test",
      description = "Micrometer annotations",
      externalReference = "test:list",
      createdAt = now,
      updatedAt = now,
    )

    given(externalTodoClient.call(TodoOperation.LIST))
      .willReturn(Mono.just(ExternalTodoResult("test", "list", "test:list")))
    given(repository.findAll()).willReturn(Flux.just(document))
    given(traceMetadata.current()).willReturn(TraceSnapshot("trace-id", "span-id"))

    val responses = todoService.findAll().collectList().block()

    assertThat(responses).hasSize(1)
    assertThat(meterRegistry.get("todo.service.list.timed").timer().count()).isEqualTo(1)
    assertThat(meterRegistry.get("todo.service.list.counted").counter().count()).isEqualTo(1.0)
    assertThat(meterRegistry.get("todo.service.list").timer().count()).isEqualTo(1)
    assertThat(meterRegistry.get("todo.list").timer().count()).isEqualTo(1)
  }

  @Configuration(proxyBeanMethods = false)
  @EnableAspectJAutoProxy(proxyTargetClass = true)
  class TestConfig {

    @Bean
    fun meterRegistry(): MeterRegistry = SimpleMeterRegistry()

    @Bean
    fun observationRegistry(meterRegistry: MeterRegistry): ObservationRegistry {
      return ObservationRegistry.create().also { registry ->
        registry.observationConfig()
          .observationHandler(DefaultMeterObservationHandler(meterRegistry))
      }
    }

    @Bean
    fun observedAspect(observationRegistry: ObservationRegistry): ObservedAspect {
      return ObservedAspect(observationRegistry)
    }

    @Bean
    fun timedAspect(meterRegistry: MeterRegistry): TimedAspect {
      return TimedAspect(meterRegistry)
    }

    @Bean
    fun countedAspect(meterRegistry: MeterRegistry): CountedAspect {
      return CountedAspect(meterRegistry)
    }

    @Bean
    fun repository(): TodoRepository = mock(TodoRepository::class.java)

    @Bean
    fun externalTodoClient(): ExternalTodoClient = mock(ExternalTodoClient::class.java)

    @Bean
    fun eventPublisher(): TodoEventPublisher = mock(TodoEventPublisher::class.java)

    @Bean
    fun traceMetadata(): TraceMetadata = mock(TraceMetadata::class.java)

    @Bean
    fun todoService(
      repository: TodoRepository,
      externalTodoClient: ExternalTodoClient,
      eventPublisher: TodoEventPublisher,
      traceMetadata: TraceMetadata,
      observationRegistry: ObservationRegistry,
    ): TodoService {
      return TodoService(
        repository,
        externalTodoClient,
        eventPublisher,
        traceMetadata,
        observationRegistry,
      )
    }
  }
}

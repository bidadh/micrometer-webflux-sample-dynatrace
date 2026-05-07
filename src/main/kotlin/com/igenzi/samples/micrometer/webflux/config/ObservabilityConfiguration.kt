package com.igenzi.samples.micrometer.webflux.config

import io.micrometer.common.annotation.NoOpValueResolver
import io.micrometer.common.annotation.ValueExpressionResolver
import io.micrometer.common.annotation.ValueResolver
import io.micrometer.core.aop.CountedAspect
import io.micrometer.core.aop.TimedAspect
import io.micrometer.core.instrument.MeterRegistry
import io.micrometer.tracing.Tracer
import io.micrometer.tracing.annotation.DefaultNewSpanParser
import io.micrometer.tracing.annotation.ImperativeMethodInvocationProcessor
import io.micrometer.tracing.annotation.MethodInvocationProcessor
import io.micrometer.tracing.annotation.NewSpanParser
import io.micrometer.tracing.annotation.SpanAspect
import org.springframework.beans.factory.BeanFactory
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration(proxyBeanMethods = false)
class ObservabilityConfiguration {

  @Bean
  fun newSpanParser(): NewSpanParser = DefaultNewSpanParser()

  @Bean
  fun spanTagValueResolver(): ValueResolver = NoOpValueResolver()

  @Bean
  fun methodInvocationProcessor(
    newSpanParser: NewSpanParser,
    tracer: Tracer,
    beanFactory: BeanFactory,
  ): MethodInvocationProcessor {
    return ImperativeMethodInvocationProcessor(
      newSpanParser,
      tracer,
      { resolverType: Class<out ValueResolver> -> beanFactory.getBean(resolverType) },
      { resolverType: Class<out ValueExpressionResolver> -> beanFactory.getBean(resolverType) },
    )
  }

  @Bean
  fun spanAspect(methodInvocationProcessor: MethodInvocationProcessor): SpanAspect {
    return SpanAspect(methodInvocationProcessor)
  }

  @Bean
  fun timedAspect(meterRegistry: MeterRegistry): TimedAspect {
    return TimedAspect(meterRegistry)
  }

  @Bean
  fun countedAspect(meterRegistry: MeterRegistry): CountedAspect {
    return CountedAspect(meterRegistry)
  }
}

package com.igenzi.samples.micrometer.webflux.todo

import org.apache.kafka.clients.admin.NewTopic
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.kafka.config.TopicBuilder
import org.springframework.web.reactive.function.client.WebClient

@Configuration(proxyBeanMethods = false)
class TodoConfiguration {

  @Bean
  @ConditionalOnProperty(prefix = "todo.events", name = ["enabled"], havingValue = "true", matchIfMissing = true)
  fun todoEventsTopic(properties: TodoEventsProperties): NewTopic {
    return TopicBuilder
      .name(properties.topic)
      .partitions(3)
      .replicas(1)
      .build()
  }

  @Bean
  @Qualifier("todoExternalWebClient")
  fun todoExternalWebClient(
    builder: WebClient.Builder,
    properties: TodoExternalApiProperties,
  ): WebClient {
    return builder
      .baseUrl(properties.baseUrl)
      .build()
  }
}

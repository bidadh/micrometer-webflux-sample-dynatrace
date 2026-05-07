package com.igenzi.samples.micrometer.webflux.delay

import java.time.Duration
import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties("delay-api")
data class DelayApiProperties(
  val delayMin: Duration = Duration.ofMillis(150),
  val delayMax: Duration = Duration.ofMillis(1250),
)

package com.igenzi.samples.micrometer.webflux

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication

@ConfigurationPropertiesScan
@SpringBootApplication
class MicrometerWebfluxSampleApplication

fun main(args: Array<String>) {
  runApplication<MicrometerWebfluxSampleApplication>(*args)
}

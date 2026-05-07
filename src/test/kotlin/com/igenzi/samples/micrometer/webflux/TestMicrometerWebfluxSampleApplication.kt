package com.igenzi.samples.micrometer.webflux

import org.springframework.boot.fromApplication
import org.springframework.boot.with


fun main(args: Array<String>) {
  fromApplication<MicrometerWebfluxSampleApplication>().with(TestcontainersConfiguration::class).run(*args)
}

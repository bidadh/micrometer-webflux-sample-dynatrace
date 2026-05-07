package com.igenzi.samples.micrometer.webflux.todo

import org.springframework.data.mongodb.repository.ReactiveMongoRepository

interface TodoRepository : ReactiveMongoRepository<TodoDocument, String>

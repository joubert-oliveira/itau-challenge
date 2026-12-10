package com.example.people.infrastructure.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Liga o publicador agendado do outbox e os ouvintes {@code @Async} do standalone. */
@Configuration(proxyBeanMethods = false)
@EnableScheduling
@EnableAsync
public class AsyncSchedulingConfig {
}

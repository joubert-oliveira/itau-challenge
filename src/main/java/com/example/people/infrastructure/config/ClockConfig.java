package com.example.people.infrastructure.config;

import java.time.Clock;
import java.time.ZoneOffset;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Relógio em UTC usado pelo domínio para datas de criação (spec: datas em UTC).
 *
 * <p>Precisão de milissegundos: o banco guarda no máximo microssegundos, e
 * sem isso a data devolvida no POST poderia diferir da lida depois no GET.
 */
@Configuration(proxyBeanMethods = false)
public class ClockConfig {

    @Bean
    Clock clock() {
        return Clock.tickMillis(ZoneOffset.UTC);
    }
}

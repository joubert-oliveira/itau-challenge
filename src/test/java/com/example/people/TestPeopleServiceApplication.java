package com.example.people;

import org.springframework.boot.SpringApplication;

/** Sobe a aplicação com PostgreSQL e Kafka em containers: ./gradlew bootTestRun */
public class TestPeopleServiceApplication {

    public static void main(String[] args) {
        SpringApplication.from(PeopleServiceApplication::main)
                .with(TestcontainersConfiguration.class)
                .run(args);
    }
}

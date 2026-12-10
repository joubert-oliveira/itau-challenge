package com.example.people.application.employee;

/** Filtro de GET /api/v1/employees, ainda sem validação. Nulos usam o padrão. */
public record ListEmployeesQuery(String status, Integer page, Integer size) {
}

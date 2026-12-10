package com.example.people.application.employee;

/** Filtro de GET /api/v1/employees/search, ainda sem validação. Nulos usam o padrão. */
public record SearchEmployeesQuery(String department, String status, Integer page, Integer size) {
}

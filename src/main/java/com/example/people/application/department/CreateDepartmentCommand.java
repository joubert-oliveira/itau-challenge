package com.example.people.application.department;

/** Dados de entrada para criar um departamento, ainda sem validação (o domínio valida). */
public record CreateDepartmentCommand(String name, String costCenterCode) {
}

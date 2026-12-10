package com.example.people.application.employee;

import com.example.people.application.shared.PageResult;
import com.example.people.domain.employee.EmployeeRepository;
import com.example.people.domain.employee.EmployeeStatus;
import com.example.people.domain.shared.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Lista colaboradores, opcionalmente por situação, ordenados por nome (spec: GET /api/v1/employees). */
@Service
public class ListEmployeesUseCase {

    private final EmployeeRepository repository;

    public ListEmployeesUseCase(EmployeeRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public PageResult<EmployeeResult> execute(ListEmployeesQuery query) {
        EmployeeStatus status = query.status() == null ? null : EmployeeStatus.of(query.status());
        PageRequest pageRequest = PageRequest.of(query.page(), query.size());
        return PageResult.from(repository.find(null, status, pageRequest), EmployeeResult::from);
    }
}

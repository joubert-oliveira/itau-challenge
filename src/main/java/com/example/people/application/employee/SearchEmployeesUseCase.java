package com.example.people.application.employee;

import com.example.people.application.shared.PageResult;
import com.example.people.domain.department.DepartmentName;
import com.example.people.domain.department.DepartmentRepository;
import com.example.people.domain.employee.EmployeeRepository;
import com.example.people.domain.employee.EmployeeStatus;
import com.example.people.domain.shared.Page;
import com.example.people.domain.shared.PageRequest;
import com.example.people.domain.shared.Text;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Busca colaboradores pelo nome do departamento, igual ignorando maiúsculas
 * e espaços das pontas (spec: GET /api/v1/employees/search). Departamento
 * inexistente devolve página vazia.
 */
@Service
public class SearchEmployeesUseCase {

    static final String DEPARTMENT_FIELD = "department";

    private final EmployeeRepository employees;
    private final DepartmentRepository departments;

    public SearchEmployeesUseCase(EmployeeRepository employees, DepartmentRepository departments) {
        this.employees = employees;
        this.departments = departments;
    }

    @Transactional(readOnly = true)
    public PageResult<EmployeeResult> execute(SearchEmployeesQuery query) {
        DepartmentName department = new DepartmentName(
                Text.required(DEPARTMENT_FIELD, query.department(), DepartmentName.MAX_LENGTH));
        EmployeeStatus status = query.status() == null ? null : EmployeeStatus.of(query.status());
        PageRequest pageRequest = PageRequest.of(query.page(), query.size());

        return departments.findByName(department)
                .map(found -> employees.find(found.id(), status, pageRequest))
                .map(page -> PageResult.from(page, EmployeeResult::from))
                .orElseGet(() -> PageResult.from(Page.empty(pageRequest), EmployeeResult::from));
    }
}

package com.example.people.interfaces.rest.employee;

import com.example.people.application.employee.CreateEmployeeUseCase;
import com.example.people.application.employee.EmployeeResult;
import com.example.people.application.employee.GetEmployeeUseCase;
import com.example.people.application.employee.InactivateEmployeeUseCase;
import com.example.people.application.employee.ListEmployeesQuery;
import com.example.people.application.employee.ListEmployeesUseCase;
import com.example.people.application.employee.SearchEmployeesQuery;
import com.example.people.application.employee.SearchEmployeesUseCase;
import com.example.people.interfaces.rest.shared.PageResponse;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * Endpoints de colaboradores. Só traduz HTTP; nenhuma regra aqui. Os
 * parâmetros de query são opcionais para o Spring: obrigatoriedade e
 * limites são validados no domínio (ADR 0009).
 */
@RestController
@RequestMapping("/api/v1/employees")
public class EmployeeController {

    private final CreateEmployeeUseCase createEmployee;
    private final GetEmployeeUseCase getEmployee;
    private final ListEmployeesUseCase listEmployees;
    private final SearchEmployeesUseCase searchEmployees;
    private final InactivateEmployeeUseCase inactivateEmployee;

    public EmployeeController(CreateEmployeeUseCase createEmployee, GetEmployeeUseCase getEmployee,
            ListEmployeesUseCase listEmployees, SearchEmployeesUseCase searchEmployees,
            InactivateEmployeeUseCase inactivateEmployee) {
        this.createEmployee = createEmployee;
        this.getEmployee = getEmployee;
        this.listEmployees = listEmployees;
        this.searchEmployees = searchEmployees;
        this.inactivateEmployee = inactivateEmployee;
    }

    @PostMapping
    public ResponseEntity<EmployeeResponse> create(@RequestBody CreateEmployeeRequest request) {
        EmployeeResult created = createEmployee.execute(request.toCommand());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(EmployeeResponse.from(created));
    }

    @GetMapping("/{id}")
    public EmployeeResponse get(@PathVariable UUID id) {
        return EmployeeResponse.from(getEmployee.execute(id));
    }

    /** Inativa (ADR 0004): 204 também para quem já estava inativo. */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> inactivate(@PathVariable UUID id) {
        inactivateEmployee.execute(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public PageResponse<EmployeeResponse> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        return PageResponse.from(listEmployees.execute(new ListEmployeesQuery(status, page, size)),
                EmployeeResponse::from);
    }

    @GetMapping("/search")
    public PageResponse<EmployeeResponse> search(
            @RequestParam(required = false) String department,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        return PageResponse.from(
                searchEmployees.execute(new SearchEmployeesQuery(department, status, page, size)),
                EmployeeResponse::from);
    }
}

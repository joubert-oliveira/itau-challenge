package com.example.people.interfaces.rest.department;

import com.example.people.application.department.CreateDepartmentUseCase;
import com.example.people.application.department.DepartmentResult;
import com.example.people.application.department.GetDepartmentUseCase;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/** Endpoints de departamentos. Só traduz HTTP; nenhuma regra aqui. */
@RestController
@RequestMapping("/api/v1/departments")
public class DepartmentController {

    private final CreateDepartmentUseCase createDepartment;
    private final GetDepartmentUseCase getDepartment;

    public DepartmentController(CreateDepartmentUseCase createDepartment, GetDepartmentUseCase getDepartment) {
        this.createDepartment = createDepartment;
        this.getDepartment = getDepartment;
    }

    @PostMapping
    public ResponseEntity<DepartmentResponse> create(@RequestBody CreateDepartmentRequest request) {
        DepartmentResult created = createDepartment.execute(request.toCommand());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(DepartmentResponse.from(created));
    }

    @GetMapping("/{id}")
    public DepartmentResponse get(@PathVariable UUID id) {
        return DepartmentResponse.from(getDepartment.execute(id));
    }
}

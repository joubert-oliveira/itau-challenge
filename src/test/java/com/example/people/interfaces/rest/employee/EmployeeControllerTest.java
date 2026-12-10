package com.example.people.interfaces.rest.employee;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.people.application.employee.CreateEmployeeCommand;
import com.example.people.application.employee.CreateEmployeeUseCase;
import com.example.people.application.employee.EmployeeResult;
import com.example.people.application.employee.GetEmployeeUseCase;
import com.example.people.application.employee.InactivateEmployeeUseCase;
import com.example.people.application.employee.ListEmployeesQuery;
import com.example.people.application.employee.ListEmployeesUseCase;
import com.example.people.application.employee.SearchEmployeesQuery;
import com.example.people.application.employee.SearchEmployeesUseCase;
import com.example.people.application.shared.PageResult;
import com.example.people.domain.employee.EmployeeErrors;
import com.example.people.domain.shared.InvalidFieldException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(EmployeeController.class)
class EmployeeControllerTest {

    private static final String PROBLEM_JSON = "application/problem+json";
    private static final UUID ID = UUID.fromString("5e4d3c2b-1a09-4f8e-9d7c-abcdef012345");
    private static final UUID DEPARTMENT_ID = UUID.fromString("1f0e9d8c-7b6a-4c5d-8e4f-abcdef012345");
    private static final UUID POSITION_ID = UUID.fromString("3c2b1a09-8f7e-4d6c-9b5a-abcdef012345");
    private static final EmployeeResult ANA = new EmployeeResult(ID, "Ana Teste", "ana.teste@example.com",
            DEPARTMENT_ID, POSITION_ID, "ACTIVE", Instant.parse("2026-12-10T12:00:00Z"));
    private static final String BODY = """
            { "name": "Ana Teste", "email": "ana.teste@example.com",
              "departmentId": "%s", "positionId": "%s" }
            """.formatted(DEPARTMENT_ID, POSITION_ID);

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private CreateEmployeeUseCase createEmployee;

    @MockitoBean
    private GetEmployeeUseCase getEmployee;

    @MockitoBean
    private ListEmployeesUseCase listEmployees;

    @MockitoBean
    private SearchEmployeesUseCase searchEmployees;

    @MockitoBean
    private InactivateEmployeeUseCase inactivateEmployee;

    @Test
    void deleteReturns204WithoutBody() throws Exception {
        mvc.perform(delete("/api/v1/employees/{id}", ID))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
        verify(inactivateEmployee).execute(ID);
    }

    @Test
    void deleteMissingReturns404() throws Exception {
        doThrow(EmployeeErrors.notFound()).when(inactivateEmployee).execute(ID);

        mvc.perform(delete("/api/v1/employees/{id}", ID))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("EMPLOYEE_NOT_FOUND"));
    }

    @Test
    void deleteWithIdThatIsNotUuidReturns400() throws Exception {
        mvc.perform(delete("/api/v1/employees/{id}", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }

    @Test
    void createReturns201WithLocationAndBody() throws Exception {
        when(createEmployee.execute(new CreateEmployeeCommand("Ana Teste", "ana.teste@example.com",
                DEPARTMENT_ID, POSITION_ID))).thenReturn(ANA);

        mvc.perform(post("/api/v1/employees").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/v1/employees/" + ID)))
                .andExpect(jsonPath("$.id").value(ID.toString()))
                .andExpect(jsonPath("$.name").value("Ana Teste"))
                .andExpect(jsonPath("$.email").value("ana.teste@example.com"))
                .andExpect(jsonPath("$.departmentId").value(DEPARTMENT_ID.toString()))
                .andExpect(jsonPath("$.positionId").value(POSITION_ID.toString()))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.createdAt").value("2026-12-10T12:00:00Z"));
    }

    @Test
    void invalidEmailReturns400WithField() throws Exception {
        when(createEmployee.execute(any()))
                .thenThrow(new InvalidFieldException("email", "email must be a valid e-mail address."));

        mvc.perform(post("/api/v1/employees").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_FIELD"))
                .andExpect(jsonPath("$.field").value("email"));
    }

    @Test
    void departmentIdThatIsNotUuidReturns400() throws Exception {
        mvc.perform(post("/api/v1/employees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "name": "Ana Teste", "email": "ana.teste@example.com",
                                  "departmentId": "abc", "positionId": "%s" }
                                """.formatted(POSITION_ID)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }

    @Test
    void takenEmailReturns409() throws Exception {
        when(createEmployee.execute(any())).thenThrow(EmployeeErrors.emailTaken());

        mvc.perform(post("/api/v1/employees").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isConflict())
                .andExpect(content().contentType(PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("EMPLOYEE_EMAIL_TAKEN"))
                .andExpect(jsonPath("$.detail").value("An employee with this e-mail already exists."));
    }

    @Test
    void unknownDepartmentReturns422WithField() throws Exception {
        when(createEmployee.execute(any())).thenThrow(EmployeeErrors.departmentNotFound());

        mvc.perform(post("/api/v1/employees").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnprocessableContent())
                .andExpect(content().contentType(PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("about:blank"))
                .andExpect(jsonPath("$.instance").value("/api/v1/employees"))
                .andExpect(jsonPath("$.code").value("EMPLOYEE_DEPARTMENT_NOT_FOUND"))
                .andExpect(jsonPath("$.field").value("departmentId"));
    }

    @Test
    void unknownPositionReturns422WithField() throws Exception {
        when(createEmployee.execute(any())).thenThrow(EmployeeErrors.positionNotFound());

        mvc.perform(post("/api/v1/employees").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("EMPLOYEE_POSITION_NOT_FOUND"))
                .andExpect(jsonPath("$.field").value("positionId"));
    }

    @Test
    void getReturnsEmployee() throws Exception {
        when(getEmployee.execute(ID)).thenReturn(ANA);

        mvc.perform(get("/api/v1/employees/{id}", ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(ID.toString()))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void getMissingReturns404() throws Exception {
        when(getEmployee.execute(ID)).thenThrow(EmployeeErrors.notFound());

        mvc.perform(get("/api/v1/employees/{id}", ID))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("EMPLOYEE_NOT_FOUND"));
    }

    @Test
    void idThatIsNotUuidReturns400() throws Exception {
        mvc.perform(get("/api/v1/employees/{id}", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }

    @Test
    void listPassesQueryAndReturnsPage() throws Exception {
        when(listEmployees.execute(new ListEmployeesQuery("inactive", 1, 5)))
                .thenReturn(new PageResult<>(List.of(ANA), 1, 5, 6, 2));

        mvc.perform(get("/api/v1/employees").param("status", "inactive").param("page", "1").param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(ID.toString()))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(5))
                .andExpect(jsonPath("$.totalElements").value(6))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    void listWithoutQueryLeavesDefaultsToTheDomain() throws Exception {
        when(listEmployees.execute(new ListEmployeesQuery(null, null, null)))
                .thenReturn(new PageResult<>(List.of(), 0, 20, 0, 0));

        mvc.perform(get("/api/v1/employees"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.size").value(20));
    }

    @Test
    void listWithInvalidSizeReturns400WithField() throws Exception {
        when(listEmployees.execute(any())).thenThrow(new InvalidFieldException("size", "size must be between 1 and 100."));

        mvc.perform(get("/api/v1/employees").param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_FIELD"))
                .andExpect(jsonPath("$.field").value("size"));
    }

    @Test
    void pageThatIsNotNumberReturns400() throws Exception {
        mvc.perform(get("/api/v1/employees").param("page", "x"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }

    @Test
    void searchPassesDepartmentAndReturnsPage() throws Exception {
        when(searchEmployees.execute(new SearchEmployeesQuery("rh", null, null, null)))
                .thenReturn(new PageResult<>(List.of(ANA), 0, 20, 1, 1));

        mvc.perform(get("/api/v1/employees/search").param("department", "rh"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(ID.toString()))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void searchWithoutDepartmentReturns400WithField() throws Exception {
        when(searchEmployees.execute(new SearchEmployeesQuery(null, null, null, null)))
                .thenThrow(new InvalidFieldException("department", "department is required."));

        mvc.perform(get("/api/v1/employees/search"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(PROBLEM_JSON))
                .andExpect(jsonPath("$.field").value("department"));
    }
}

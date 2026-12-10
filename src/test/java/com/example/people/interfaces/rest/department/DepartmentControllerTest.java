package com.example.people.interfaces.rest.department;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.people.application.department.CreateDepartmentCommand;
import com.example.people.application.department.CreateDepartmentUseCase;
import com.example.people.application.department.DepartmentResult;
import com.example.people.application.department.GetDepartmentUseCase;
import com.example.people.domain.department.DepartmentErrors;
import com.example.people.domain.shared.InvalidFieldException;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(DepartmentController.class)
class DepartmentControllerTest {

    private static final String PROBLEM_JSON = "application/problem+json";
    private static final UUID ID = UUID.fromString("7f1d9a3e-2b4c-4d5e-8f60-123456789abc");
    private static final DepartmentResult RH =
            new DepartmentResult(ID, "RH", "CC1001", Instant.parse("2026-12-10T12:00:00Z"));

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private CreateDepartmentUseCase createDepartment;

    @MockitoBean
    private GetDepartmentUseCase getDepartment;

    @Test
    void createReturns201WithLocationAndBody() throws Exception {
        when(createDepartment.execute(new CreateDepartmentCommand("RH", "CC1001"))).thenReturn(RH);

        mvc.perform(post("/api/v1/departments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "name": "RH", "costCenterCode": "CC1001" }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/v1/departments/" + ID)))
                .andExpect(jsonPath("$.id").value(ID.toString()))
                .andExpect(jsonPath("$.name").value("RH"))
                .andExpect(jsonPath("$.costCenterCode").value("CC1001"))
                .andExpect(jsonPath("$.createdAt").value("2026-12-10T12:00:00Z"));
    }

    @Test
    void invalidFieldReturns400WithField() throws Exception {
        when(createDepartment.execute(any()))
                .thenThrow(new InvalidFieldException("costCenterCode", "costCenterCode is required."));

        mvc.perform(post("/api/v1/departments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "name": "RH" }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("about:blank"))
                .andExpect(jsonPath("$.title").value("Bad Request"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").value("costCenterCode is required."))
                .andExpect(jsonPath("$.instance").value("/api/v1/departments"))
                .andExpect(jsonPath("$.code").value("INVALID_FIELD"))
                .andExpect(jsonPath("$.field").value("costCenterCode"));
    }

    @Test
    void duplicateReturns409WithCode() throws Exception {
        when(createDepartment.execute(any())).thenThrow(DepartmentErrors.nameTaken());

        mvc.perform(post("/api/v1/departments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "name": "rh", "costCenterCode": "CC2002" }
                                """))
                .andExpect(status().isConflict())
                .andExpect(content().contentType(PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("DEPARTMENT_NAME_TAKEN"))
                .andExpect(jsonPath("$.field").doesNotExist());
    }

    @Test
    void malformedJsonReturns400() throws Exception {
        mvc.perform(post("/api/v1/departments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"name\": "))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }

    @Test
    void getReturnsDepartment() throws Exception {
        when(getDepartment.execute(ID)).thenReturn(RH);

        mvc.perform(get("/api/v1/departments/{id}", ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(ID.toString()))
                .andExpect(jsonPath("$.name").value("RH"));
    }

    @Test
    void getMissingReturns404() throws Exception {
        when(getDepartment.execute(ID)).thenThrow(DepartmentErrors.notFound());

        mvc.perform(get("/api/v1/departments/{id}", ID))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("DEPARTMENT_NOT_FOUND"));
    }

    @Test
    void idThatIsNotUuidReturns400() throws Exception {
        mvc.perform(get("/api/v1/departments/{id}", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }

    @Test
    void unexpectedErrorReturns500WithoutInternalDetail() throws Exception {
        when(getDepartment.execute(ID)).thenThrow(new IllegalStateException("SQL with internal details"));

        mvc.perform(get("/api/v1/departments/{id}", ID))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentType(PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.detail").value("An unexpected error occurred."));
    }
}

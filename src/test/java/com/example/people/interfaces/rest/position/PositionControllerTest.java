package com.example.people.interfaces.rest.position;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.people.application.position.CreatePositionCommand;
import com.example.people.application.position.CreatePositionUseCase;
import com.example.people.application.position.GetPositionUseCase;
import com.example.people.application.position.PositionResult;
import com.example.people.domain.position.PositionErrors;
import com.example.people.domain.shared.InvalidFieldException;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(PositionController.class)
class PositionControllerTest {

    private static final String PROBLEM_JSON = "application/problem+json";
    private static final UUID ID = UUID.fromString("3c2b1a09-8f7e-4d6c-9b5a-abcdef012345");
    private static final PositionResult ANALISTA =
            new PositionResult(ID, "Analista", "PLENO", Instant.parse("2026-12-10T12:00:00Z"));

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private CreatePositionUseCase createPosition;

    @MockitoBean
    private GetPositionUseCase getPosition;

    @Test
    void createReturns201WithLocationAndBody() throws Exception {
        when(createPosition.execute(new CreatePositionCommand("Analista", "pleno"))).thenReturn(ANALISTA);

        mvc.perform(post("/api/v1/positions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "title": "Analista", "level": "pleno" }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/v1/positions/" + ID)))
                .andExpect(jsonPath("$.id").value(ID.toString()))
                .andExpect(jsonPath("$.title").value("Analista"))
                .andExpect(jsonPath("$.level").value("PLENO"))
                .andExpect(jsonPath("$.createdAt").value("2026-12-10T12:00:00Z"));
    }

    @Test
    void invalidLevelReturns400WithField() throws Exception {
        when(createPosition.execute(any()))
                .thenThrow(new InvalidFieldException("level", "level must be one of: JUNIOR, PLENO, SENIOR."));

        mvc.perform(post("/api/v1/positions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "title": "Analista", "level": "TRAINEE" }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("about:blank"))
                .andExpect(jsonPath("$.instance").value("/api/v1/positions"))
                .andExpect(jsonPath("$.code").value("INVALID_FIELD"))
                .andExpect(jsonPath("$.field").value("level"));
    }

    @Test
    void duplicateReturns409WithCode() throws Exception {
        when(createPosition.execute(any())).thenThrow(PositionErrors.alreadyExists());

        mvc.perform(post("/api/v1/positions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "title": "analista", "level": "PLENO" }
                                """))
                .andExpect(status().isConflict())
                .andExpect(content().contentType(PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("POSITION_ALREADY_EXISTS"));
    }

    @Test
    void malformedJsonReturns400() throws Exception {
        mvc.perform(post("/api/v1/positions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"title\": "))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }

    @Test
    void getReturnsPosition() throws Exception {
        when(getPosition.execute(ID)).thenReturn(ANALISTA);

        mvc.perform(get("/api/v1/positions/{id}", ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(ID.toString()))
                .andExpect(jsonPath("$.level").value("PLENO"));
    }

    @Test
    void getMissingReturns404() throws Exception {
        when(getPosition.execute(ID)).thenThrow(PositionErrors.notFound());

        mvc.perform(get("/api/v1/positions/{id}", ID))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("POSITION_NOT_FOUND"));
    }

    @Test
    void idThatIsNotUuidReturns400() throws Exception {
        mvc.perform(get("/api/v1/positions/{id}", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }
}

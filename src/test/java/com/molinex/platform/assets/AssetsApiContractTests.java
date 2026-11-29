package com.molinex.platform.assets;

import com.molinex.platform.assets.application.internal.commandservices.MachineCommandServiceImpl;
import com.molinex.platform.assets.application.internal.queryservices.MachineQueryServiceImpl;
import com.molinex.platform.assets.domain.model.valueobjects.MachineCode;
import com.molinex.platform.assets.domain.repositories.MachineRepository;
import com.molinex.platform.assets.interfaces.rest.MachinesController;
import com.molinex.platform.shared.interfaces.rest.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import java.util.Optional;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AssetsApiContractTests {
    private final MachineRepository machines = mock(MachineRepository.class);
    private MockMvc mvc;
    private static final String BODY = """
            {"code":"M-1","name":"Husker","model":"H-200","status":"OPERATIONAL",
             "statusChangedAt":"2026-10-03T10:00:00Z"}
            """;

    @BeforeEach void setup() {
        mvc = MockMvcBuilders.standaloneSetup(new MachinesController(
                new MachineCommandServiceImpl(machines), new MachineQueryServiceImpl(machines)))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    @Test void duplicateMachineCodeReturnsConflictWithoutPersisting() throws Exception {
        when(machines.existsByCode(new MachineCode("M-1"))).thenReturn(true);
        mvc.perform(post("/api/v1/machines").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("MACHINE_CONFLICT"));
        verify(machines, never()).save(any());
    }

    @Test void databaseConflictAndUnexpectedFailureUseDocumentedProblemResponses() throws Exception {
        when(machines.save(any())).thenThrow(new DataIntegrityViolationException("private database detail"));
        mvc.perform(post("/api/v1/machines").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isConflict())
                .andExpect(content().string(not(containsString("private database detail"))));
        doThrow(new IllegalStateException("private database detail")).when(machines).save(any());
        mvc.perform(post("/api/v1/machines").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("UNEXPECTED_ERROR"))
                .andExpect(content().string(not(containsString("private database detail"))));
    }

    @Test void invalidAndMissingMachineIdentifiersAreDifferentResponses() throws Exception {
        when(machines.findById(any())).thenReturn(Optional.empty());
        mvc.perform(get("/api/v1/machines/0")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/machines/not-a-number")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/machines/99/status")).andExpect(status().isNotFound());
    }

    @Test void missingRegistrationTimestampAndOversizedCodeAreRejected() throws Exception {
        mvc.perform(post("/api/v1/machines").contentType(MediaType.APPLICATION_JSON)
                .content(BODY.replace("\"2026-10-03T10:00:00Z\"", "null")))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/machines").contentType(MediaType.APPLICATION_JSON)
                .content(BODY.replace("M-1", "x".repeat(51))))
                .andExpect(status().isBadRequest());
        verify(machines, never()).save(any());
    }
}

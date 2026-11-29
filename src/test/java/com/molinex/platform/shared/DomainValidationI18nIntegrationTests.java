package com.molinex.platform.shared;

import com.molinex.platform.iam.domain.repositories.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.context.WebApplicationContext;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.hasItem;

@SpringBootTest(properties = {
        "spring.profiles.active=audit", "JWT_SECRET=" + SecurityTestRequests.TEST_SECRET,
        "spring.datasource.url=jdbc:h2:mem:domain-validation-i18n;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop", "spring.jpa.show-sql=false", "spring.jpa.open-in-view=false"
})
class DomainValidationI18nIntegrationTests extends com.molinex.platform.shared.MillScopedIntegrationTest {
    @Autowired WebApplicationContext context;
    @Autowired UserRepository users;
    private MockMvc mvc;

    @BeforeEach
    void setUp() { mvc = SecurityTestRequests.authenticated(context); }

    @Test
    void jakartaFieldMessagesUseTheRequestLanguage() throws Exception {
        for (var language : new String[]{"en", "es"}) {
            mvc.perform(post("/api/v1/maintenance-records").header("Accept-Language", language)
                    .contentType(MediaType.APPLICATION_JSON).content("{}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.invalidParams[?(@.field == 'machineId')].message")
                            .value(hasItem(language.equals("es") ? "es obligatorio" : "is required")));
        }
    }

    @Test
    void applicationErrorDetailsAreTranslatedWithoutChangingTheirHttpContract() throws Exception {
        var body = """
                {"machineId":1,"type":"PREVENTIVE","performedAt":"2026-11-27T10:00:00Z",
                 "description":"Inspection","responsiblePrincipalId":1,"responsibleDisplayName":"Ana",
                 "failure":"Bearing wear"}
                """;
        mvc.perform(post("/api/v1/maintenance-records").header("Accept-Language", "es")
                .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.title").value("Validation Error"))
                .andExpect(jsonPath("$.detail").value("Validación fallida"))
                .andExpect(jsonPath("$.details").value("Un mantenimiento preventivo no puede incluir información correctiva"));
        mvc.perform(post("/api/v1/maintenance-records").header("Accept-Language", "en")
                .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details").value("Preventive maintenance cannot carry corrective information"));
    }

    @Test
    void valueObjectAndQueryGuardsReachTheLocalizedRestBoundary() throws Exception {
        mvc.perform(get("/api/v1/operational-readings").param("machineId", "0").header("Accept-Language", "es"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details").value("El identificador de la máquina debe ser positivo"));
        mvc.perform(get("/api/v1/operational-readings").param("machineId", "0").header("Accept-Language", "en"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details").value("Machine identifier must be positive"));
        mvc.perform(get("/api/v1/operational-readings").param("machineId", "0").header("Accept-Language", "fr"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details").value("Machine identifier must be positive"));
    }

    @Test
    void malformedJsonUsesLocalizedDetailsRatherThanAnEnglishLiteral() throws Exception {
        mvc.perform(post("/api/v1/commercial-inquiries").header("Accept-Language", "es")
                .contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details").value("El JSON, el identificador o el parámetro de consulta no es válido"));
        mvc.perform(post("/api/v1/commercial-inquiries").header("Accept-Language", "en")
                .contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details").value("Invalid JSON, identifier or query parameter"));
    }

    @Test
    void conflictContextIsLocalizedAsWellAsTheGeneralErrorMessage() throws Exception {
        String email = users.findAllByMillId(new com.molinex.platform.iam.domain.model.valueobjects.MillId(fixtureMillId())).getFirst().getEmail().value();
        var body = """
                {"email":"%s","password":"ExampleOnly123!","fullName":"Duplicate user","role":"OPERATOR"}
                """.formatted(email);
        mvc.perform(post("/api/v1/users").header("Accept-Language", "es")
                .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("USER_CONFLICT"))
                .andExpect(jsonPath("$.detail").value("El correo ya está registrado"))
                .andExpect(jsonPath("$.details").value("El correo ya está registrado"));
    }
}


package com.molinex.platform.iam.infrastructure.authorization.sfs.pipeline;

import com.molinex.platform.shared.application.result.ApplicationError;

import com.molinex.platform.shared.interfaces.rest.transform.ProblemDetailFromApplicationErrorAssembler;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.LocaleResolver;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;

/** Security filters run before MVC advice; use the same localized ProblemDetail contract here. */
@Component
public class SecurityProblemWriter {
    private final LocaleResolver locales;
    private final JsonMapper json = JsonMapper.builder().build();

    public SecurityProblemWriter(LocaleResolver locales) {
        this.locales = locales;
    }

    public void write(HttpServletRequest request, HttpServletResponse response, boolean forbidden)
            throws IOException {
        var previous = LocaleContextHolder.getLocaleContext();
        try {
            LocaleContextHolder.setLocale(locales.resolveLocale(request));
            var error = forbidden
                    ? new ApplicationError("AUTHORIZATION_ERROR", "You do not have permission to perform this operation.")
                    : new ApplicationError("AUTHENTICATION_REQUIRED", "A valid bearer token is required.");
            var problem = ProblemDetailFromApplicationErrorAssembler.toProblemDetailFromApplicationError(error);
            var body = new LinkedHashMap<String, Object>();
            body.put("type", problem.getType().toString());
            body.put("title", problem.getTitle());
            body.put("status", problem.getStatus());
            body.put("detail", problem.getDetail());
            body.put("instance", request.getRequestURI());
            body.put("code", error.code());
            response.setStatus(problem.getStatus());
            response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            if (!forbidden) response.setHeader("WWW-Authenticate", "Bearer");
            json.writeValue(response.getWriter(), body);
        } finally {
            if (previous == null) LocaleContextHolder.resetLocaleContext();
            else LocaleContextHolder.setLocaleContext(previous);
        }
    }
}

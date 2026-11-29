package com.molinex.platform.iam.infrastructure.documentation.openapi;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.examples.Example;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.List;
import java.util.Map;

@Configuration
public class SecurityOpenApiConfiguration {
    @Bean
    public OperationCustomizer roleAuthorizationDocumentation() {
        return (operation, handler) -> {
            var guard = AnnotatedElementUtils.findMergedAnnotation(handler.getMethod(), PreAuthorize.class);
            if (guard == null)
                guard = AnnotatedElementUtils.findMergedAnnotation(handler.getBeanType(), PreAuthorize.class);
            if (guard != null && !operation.getResponses().containsKey("403"))
                operation.getResponses().addApiResponse("403", forbiddenResponse());
            return operation;
        };
    }

    @Bean
    public OpenApiCustomizer bearerAuthenticationDocumentation() {
        return api -> {
            if (api.getComponents() == null) api.setComponents(new Components());
            api.getComponents().addSecuritySchemes("bearerAuth",
                    new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT"));
            api.getComponents().addSecuritySchemes("purchaseRecovery", new SecurityScheme()
                    .type(SecurityScheme.Type.APIKEY).in(SecurityScheme.In.HEADER).name("X-Purchase-Token")
                    .description("Private recovery credential for this purchase. Not a JWT; never share or publish it."));
            if (api.getPaths() == null) return;
            api.getPaths().forEach((path, item) -> item.readOperationsMap().forEach((method, operation) -> {
                boolean publicOperation = method.name().equals("POST")
                        && (path.equals("/api/v1/tokens") || path.equals("/api/v1/commercial-inquiries") || path.equals("/api/v1/registrations") || path.equals("/api/v1/payments/stripe/webhook"))
                        || method.name().equals("GET") && (path.equals("/api/v1/plans") || path.startsWith("/api/v1/plans/"));
                boolean visitorPurchase = path.equals("/api/v1/purchases") || path.startsWith("/api/v1/purchases/");
                if (visitorPurchase) {
                    operation.setSecurity(List.of(new SecurityRequirement().addList("purchaseRecovery")));
                    return;
                }
                operation.setSecurity(publicOperation ? List.of() : List.of(new SecurityRequirement().addList("bearerAuth")));
                if (!publicOperation && !operation.getResponses().containsKey("401"))
                    operation.getResponses().addApiResponse("401", unauthorizedResponse());
            }));
        };
    }

    private ApiResponse unauthorizedResponse() {
        return new ApiResponse().description("A signed, unexpired bearer token for an active account is required")
                .content(new Content().addMediaType("application/problem+json", new MediaType()
                        .schema(new Schema<>().$ref("#/components/schemas/ApiProblemResource"))
                        .addExamples("unauthorized", new Example().value(Map.of(
                                "type", "/api/v1/errors/authentication-required", "title", "Unauthorized",
                                "status", 401, "detail", "A valid bearer token is required.",
                                "code", "AUTHENTICATION_REQUIRED")))));
    }

    private ApiResponse forbiddenResponse() {
        return new ApiResponse().description("The current account does not have permission for this operation")
                .content(new Content().addMediaType("application/problem+json", new MediaType()
                        .schema(new Schema<>().$ref("#/components/schemas/ApiProblemResource"))
                        .addExamples("forbidden", new Example().value(Map.of(
                                "type", "/api/v1/errors/authorization-error", "title", "Forbidden",
                                "status", 403, "detail", "You do not have permission to perform this operation.",
                                "code", "AUTHORIZATION_ERROR")))));
    }
}

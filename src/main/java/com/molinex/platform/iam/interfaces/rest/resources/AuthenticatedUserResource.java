package com.molinex.platform.iam.interfaces.rest.resources;

public record AuthenticatedUserResource(
        @io.swagger.v3.oas.annotations.media.Schema(example="1") Integer id,
        @io.swagger.v3.oas.annotations.media.Schema(example="ana@example.test") String email,
        @io.swagger.v3.oas.annotations.media.Schema(example="TECHNICIAN") String role,
        @io.swagger.v3.oas.annotations.media.Schema(example="example.jwt.token") String token,
        @io.swagger.v3.oas.annotations.media.Schema(description="Selected mill; null when selection is required", example="1") Long millId
) {
}

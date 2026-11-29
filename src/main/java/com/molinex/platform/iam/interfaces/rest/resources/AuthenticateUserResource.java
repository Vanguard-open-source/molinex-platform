package com.molinex.platform.iam.interfaces.rest.resources;

public record AuthenticateUserResource(
        @io.swagger.v3.oas.annotations.media.Schema(example="ana@example.test") String email,
        @io.swagger.v3.oas.annotations.media.Schema(example="ana@example.test") String username,
        @io.swagger.v3.oas.annotations.media.Schema(example="ExampleOnly123!") String password,
        @io.swagger.v3.oas.annotations.media.Schema(description="Mill to select; optional for an account with one membership", example="1") Long millId
) {
}

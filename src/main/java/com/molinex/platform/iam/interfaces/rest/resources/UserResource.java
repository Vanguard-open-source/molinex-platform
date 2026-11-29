package com.molinex.platform.iam.interfaces.rest.resources;

import com.molinex.platform.iam.domain.model.valueobjects.AccountStatus;
import com.molinex.platform.iam.domain.model.valueobjects.Role;
import io.swagger.v3.oas.annotations.media.Schema;

public record UserResource(
        @Schema(example = "1") Integer id,
        @Schema(example = "operator@example.test") String email,
        @Schema(example = "Ana Perez") String fullName,
        Role role,
        AccountStatus status,
        @Schema(example = "1") Long millId
) {}


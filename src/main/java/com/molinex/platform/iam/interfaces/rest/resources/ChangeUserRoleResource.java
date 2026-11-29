package com.molinex.platform.iam.interfaces.rest.resources;

import com.molinex.platform.iam.domain.model.valueobjects.Role;
import jakarta.validation.constraints.NotNull;

public record ChangeUserRoleResource(@NotNull(message = "{validation.not-null}") Role role) {}


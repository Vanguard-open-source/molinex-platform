package com.molinex.platform.iam.interfaces.rest.resources;
import com.molinex.platform.iam.domain.model.valueobjects.Role;
import jakarta.validation.constraints.*;
public record GrantMillMembershipResource(
    @NotBlank(message = "{validation.not-blank}") @Email(message = "{validation.email}") String email,
    @NotNull(message = "{validation.not-null}") Role role
) {}


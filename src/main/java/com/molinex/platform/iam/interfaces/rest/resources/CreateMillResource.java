package com.molinex.platform.iam.interfaces.rest.resources;
import jakarta.validation.constraints.*;
public record CreateMillResource(
    @NotBlank(message = "{validation.not-blank}") @Size(max = 150, message = "{validation.size}") String name,
    @NotBlank(message = "{validation.not-blank}") @Size(max = 150, message = "{validation.size}") String companyName
) {}


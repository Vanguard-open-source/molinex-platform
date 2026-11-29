package com.molinex.platform.iam.interfaces.rest.resources;
import com.molinex.platform.iam.domain.model.valueobjects.*;
public record MillResource(Long id, String name, String companyName, Role role, MillStatus status) {}


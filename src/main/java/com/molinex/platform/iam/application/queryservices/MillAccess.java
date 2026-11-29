package com.molinex.platform.iam.application.queryservices;
import com.molinex.platform.iam.domain.model.aggregates.Mill;
import com.molinex.platform.iam.domain.model.valueobjects.Role;
public record MillAccess(Mill mill, Role role) {}


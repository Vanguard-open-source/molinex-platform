package com.molinex.platform.iam.domain.model.events;

import com.molinex.platform.iam.domain.model.valueobjects.Role;

public record UserRoleChanged(Integer userId, Long millId, Role previousRole, Role role) {}


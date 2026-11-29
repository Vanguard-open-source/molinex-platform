package com.molinex.platform.iam.domain.model.events;
import com.molinex.platform.iam.domain.model.valueobjects.Role;
public record UserMembershipGranted(Integer userId, Long millId, Role role) {}


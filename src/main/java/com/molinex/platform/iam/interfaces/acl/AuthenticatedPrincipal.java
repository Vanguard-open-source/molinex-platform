package com.molinex.platform.iam.interfaces.acl;

public record AuthenticatedPrincipal(
        Integer subject,
        Long millId,
        String role
) {
    public AuthenticatedPrincipal {
        if (subject == null || subject <= 0 || (millId == null) != (role == null))
            throw new IllegalArgumentException("validation.principal.invalid");
        if (millId != null && millId <= 0) throw new IllegalArgumentException("validation.mill.id.positive");
    }
}

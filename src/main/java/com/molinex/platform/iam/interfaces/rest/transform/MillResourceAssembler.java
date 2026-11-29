package com.molinex.platform.iam.interfaces.rest.transform;
import com.molinex.platform.iam.application.queryservices.MillAccess;
import com.molinex.platform.iam.domain.model.aggregates.Mill;
import com.molinex.platform.iam.domain.model.valueobjects.Role;
import com.molinex.platform.iam.interfaces.rest.resources.MillResource;
public final class MillResourceAssembler {
    private MillResourceAssembler() {}
    public static MillResource toResource(MillAccess access) { return toResource(access.mill(), access.role()); }
    public static MillResource toResource(Mill mill, Role role) {
        return new MillResource(mill.getId().value(), mill.getName().value(), mill.getCompanyName().value(), role, mill.getStatus());
    }
}


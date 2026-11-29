package com.molinex.platform.iam.application.queryservices;

import com.molinex.platform.iam.domain.model.queries.GetAllRolesQuery;
import com.molinex.platform.iam.domain.model.valueobjects.Role;
import java.util.List;

public interface RoleQueryService {
    List<Role> handle(GetAllRolesQuery query);
}


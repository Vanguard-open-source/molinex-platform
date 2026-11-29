package com.molinex.platform.iam.application.internal.queryservices;

import com.molinex.platform.iam.application.queryservices.RoleQueryService;
import com.molinex.platform.iam.domain.model.queries.GetAllRolesQuery;
import com.molinex.platform.iam.domain.model.valueobjects.Role;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class RoleQueryServiceImpl implements RoleQueryService {
    @Override
    @PreAuthorize("hasRole('ADMINISTRATOR')")
    public List<Role> handle(GetAllRolesQuery query) {
        return List.of(Role.values());
    }
}


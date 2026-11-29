package com.molinex.platform.iam.application.internal.queryservices;

import com.molinex.platform.iam.application.queryservices.UserQueryService;
import com.molinex.platform.iam.domain.model.aggregates.User;
import com.molinex.platform.iam.domain.model.queries.GetAllUsersQuery;
import com.molinex.platform.iam.domain.model.queries.GetUserByIdQuery;
import com.molinex.platform.iam.domain.repositories.UserRepository;
import com.molinex.platform.iam.domain.model.valueobjects.MillId;
import com.molinex.platform.shared.application.tenancy.CurrentMillProvider;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class UserQueryServiceImpl implements UserQueryService {
    private final UserRepository users;
    private final CurrentMillProvider currentMill;

    public UserQueryServiceImpl(UserRepository users, CurrentMillProvider currentMill) {
        this.users = users;
        this.currentMill = currentMill;
    }

    @Override
    @PreAuthorize("hasRole('ADMINISTRATOR')")
    public List<User> handle(GetAllUsersQuery query) {
        return users.findAllByMillId(new MillId(currentMill.requireMillId()));
    }

    @Override
    @PreAuthorize("hasRole('ADMINISTRATOR') or authentication.name == #p0.userId().value().toString()")
    public Optional<User> handle(GetUserByIdQuery query) {
        return currentMill.currentMillId().map(id -> users.findByIdAndMillId(query.userId(), new MillId(id)))
                .orElseGet(() -> users.findById(query.userId()));
    }
}


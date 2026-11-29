package com.molinex.platform.iam.application.internal.queryservices;
import com.molinex.platform.iam.application.queryservices.*;
import com.molinex.platform.iam.domain.model.queries.*;
import com.molinex.platform.iam.domain.model.valueobjects.*;
import com.molinex.platform.iam.domain.repositories.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Optional;

@Service @RequiredArgsConstructor @Transactional(readOnly = true)
public class MillQueryServiceImpl implements MillQueryService {
    private final UserRepository users;
    private final MillRepository mills;

    @PreAuthorize("isAuthenticated() and authentication.name == #p0.userId().value().toString()")
    public List<MillAccess> handle(GetUserMillsQuery query) {
        return users.findById(query.userId()).stream().flatMap(user -> user.getMemberships().stream())
                .flatMap(membership -> mills.findById(membership.millId())
                        .filter(mill -> mill.getStatus() == MillStatus.ACTIVE)
                        .map(mill -> new MillAccess(mill, membership.role())).stream())
                .sorted(java.util.Comparator.comparing(access -> access.mill().getId().value())).toList();
    }

    @PreAuthorize("isAuthenticated() and authentication.name == #p0.userId().value().toString()")
    public Optional<MillAccess> handle(GetUserMillByIdQuery query) {
        return users.findById(query.userId()).flatMap(user -> user.roleIn(query.millId()))
                .flatMap(role -> mills.findById(query.millId()).filter(mill -> mill.getStatus() == MillStatus.ACTIVE)
                        .map(mill -> new MillAccess(mill, role)));
    }
}


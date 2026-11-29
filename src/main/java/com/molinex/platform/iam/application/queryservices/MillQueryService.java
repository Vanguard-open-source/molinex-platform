package com.molinex.platform.iam.application.queryservices;
import com.molinex.platform.iam.domain.model.queries.*;
import java.util.List;
import java.util.Optional;
public interface MillQueryService {
    List<MillAccess> handle(GetUserMillsQuery query);
    Optional<MillAccess> handle(GetUserMillByIdQuery query);
}


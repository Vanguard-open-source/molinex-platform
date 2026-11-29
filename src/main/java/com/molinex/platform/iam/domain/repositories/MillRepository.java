package com.molinex.platform.iam.domain.repositories;
import com.molinex.platform.iam.domain.model.aggregates.Mill;
import com.molinex.platform.iam.domain.model.valueobjects.MillId;
import java.util.List;
import java.util.Optional;
public interface MillRepository {
    Mill save(Mill mill);
    Optional<Mill> findById(MillId id);
    List<Mill> findActive();
}


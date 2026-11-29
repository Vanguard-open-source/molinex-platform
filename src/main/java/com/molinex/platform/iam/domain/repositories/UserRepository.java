package com.molinex.platform.iam.domain.repositories;

import java.util.List;
import java.util.Optional;

import com.molinex.platform.iam.domain.model.aggregates.User;
import com.molinex.platform.iam.domain.model.valueobjects.EmailAddress;
import com.molinex.platform.iam.domain.model.valueobjects.UserId;
import com.molinex.platform.iam.domain.model.valueobjects.MillId;

public interface UserRepository {
    User save(User aggregate);

    Optional<User> findById(UserId id);

    List<User> findAllByMillId(MillId millId);

    Optional<User> findByIdAndMillId(UserId id, MillId millId);

    boolean existsByEmail(EmailAddress email);

    Optional<User> findByEmail(EmailAddress email);
}

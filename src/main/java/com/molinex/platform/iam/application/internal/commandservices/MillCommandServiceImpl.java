package com.molinex.platform.iam.application.internal.commandservices;

import com.molinex.platform.iam.application.commandservices.*;
import com.molinex.platform.iam.application.internal.outboundservices.hashing.HashingService;
import com.molinex.platform.iam.domain.model.aggregates.*;
import com.molinex.platform.iam.domain.model.commands.*;
import com.molinex.platform.iam.domain.model.valueobjects.*;
import com.molinex.platform.iam.domain.repositories.*;
import com.molinex.platform.shared.application.result.*;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import java.util.List;

@Service @RequiredArgsConstructor
public class MillCommandServiceImpl implements MillCommandService {
    private final UserRepository users;
    private final MillRepository mills;
    private final HashingService hashing;
    private final TransactionTemplate transactions;

    @Override
    public Result<RegisteredMillOwner, ApplicationError> handle(RegisterMillOwnerCommand command) {
        try {
            return transactions.execute(status -> {
                var email = new EmailAddress(command.email());
                if (users.existsByEmail(email))
                    return Result.failure(ApplicationError.conflict("User", "error.user-conflict.message"));
                var owner = users.save(new User(null, email, new PasswordHash(hashing.encode(command.password())),
                        new UserProfile(command.fullName()), List.of(), AccountStatus.ACTIVE));
                var mill = registerMill(owner, command.millName(), command.companyName());
                return Result.success(new RegisteredMillOwner(owner.getId(), mill.getId()));
            });
        } catch (DataIntegrityViolationException ex) {
            return Result.failure(ApplicationError.conflict("Registration", "error.persistence-conflict.message"));
        }
    }

    @Override
    @PreAuthorize("hasRole('ADMINISTRATOR') and authentication.name == #p0.ownerId().value().toString()")
    public Result<Mill, ApplicationError> handle(CreateMillCommand command) {
        return transactions.execute(status -> {
            var owner = users.findById(command.ownerId());
            if (owner.isEmpty()) return Result.failure(ApplicationError.notFound("User", command.ownerId().value().toString()));
            return Result.success(registerMill(owner.get(), command.name(), command.companyName()));
        });
    }

    private Mill registerMill(User owner, String name, String companyName) {
        var mill = mills.save(new Mill(null, new MillName(name), new CompanyName(companyName), owner.getId(), MillStatus.ACTIVE));
        owner.grantMembership(mill.getId(), Role.ADMINISTRATOR);
        users.save(owner);
        return mill;
    }
}


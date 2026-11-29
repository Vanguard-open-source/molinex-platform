package com.molinex.platform.iam.application.internal.commandservices;

import com.molinex.platform.iam.application.commandservices.UserCommandService;
import com.molinex.platform.iam.application.internal.outboundservices.hashing.HashingService;
import com.molinex.platform.iam.domain.model.aggregates.User;
import com.molinex.platform.iam.domain.model.commands.*;
import com.molinex.platform.iam.domain.model.valueobjects.*;
import com.molinex.platform.iam.domain.repositories.UserRepository;
import com.molinex.platform.iam.domain.repositories.MillRepository;
import com.molinex.platform.shared.application.tenancy.CurrentMillProvider;
import com.molinex.platform.shared.application.result.ApplicationError;
import com.molinex.platform.shared.application.result.Result;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class UserCommandServiceImpl implements UserCommandService {
    private final UserRepository users;
    private final HashingService hashing;
    private final CurrentMillProvider currentMill;
    private final MillRepository mills;

    public UserCommandServiceImpl(UserRepository users, HashingService hashing, CurrentMillProvider currentMill, MillRepository mills) {
        this.users = users;
        this.hashing = hashing;
        this.currentMill = currentMill;
        this.mills = mills;
    }

    @Override
    @PreAuthorize("hasRole('ADMINISTRATOR')")
    public Result<User, ApplicationError> handle(RegisterUserCommand command) {
        var email = new EmailAddress(command.email());
        if (users.existsByEmail(email))
            return Result.failure(ApplicationError.conflict("User", "error.user-conflict.message"));
        var user = new User(null, email, new PasswordHash(hashing.encode(command.password())),
                new UserProfile(command.fullName()), java.util.List.of(new MillMembership(new MillId(currentMill.requireMillId()), command.role())), AccountStatus.ACTIVE);
        users.save(user);
        return Result.success(user);
    }

    @Override
    @PreAuthorize("hasRole('ADMINISTRATOR')")
    public Result<User, ApplicationError> handle(ChangeUserRoleCommand command) {
        var millId = new MillId(currentMill.requireMillId());
        var account = users.findByIdAndMillId(command.userId(), millId);
        if (account.isEmpty()) return missing(command.userId());
        var mill = mills.findById(millId).orElseThrow();
        if (mill.getOwnerId().equals(command.userId()) && command.role() != Role.ADMINISTRATOR)
            return Result.failure(ApplicationError.validationError("Mill", "validation.mill.owner-admin.required"));
        var user = account.get();
        user.changeRole(millId, command.role());
        users.save(user);
        return Result.success(user);
    }

    @Override
    @PreAuthorize("isAuthenticated() and authentication.name == #p0.userId().value().toString()")
    public Result<User, ApplicationError> handle(UpdateUserProfileCommand command) {
        var account = users.findById(command.userId());
        if (account.isEmpty()) return missing(command.userId());
        var user = account.get();
        user.updateProfile(new UserProfile(command.fullName()));
        users.save(user);
        return Result.success(user);
    }

    private Result<User, ApplicationError> missing(UserId id) {
        return Result.failure(ApplicationError.notFound("User", id.value().toString()));
    }

    @Override
    @PreAuthorize("hasRole('ADMINISTRATOR')")
    public Result<User, ApplicationError> handle(GrantMillMembershipCommand command) {
        var millId = new MillId(currentMill.requireMillId());
        var account = users.findByEmail(new EmailAddress(command.email()));
        if (account.isEmpty()) return Result.failure(ApplicationError.notFound("User", command.email()));
        var user = account.get();
        if (user.roleIn(millId).isPresent())
            return Result.failure(ApplicationError.conflict("Membership", "error.membership-conflict.message"));
        user.grantMembership(millId, command.role());
        return Result.success(users.save(user));
    }

    @Override
    @PreAuthorize("hasRole('ADMINISTRATOR')")
    public Result<UserId, ApplicationError> handle(RevokeMillMembershipCommand command) {
        var millId = new MillId(currentMill.requireMillId());
        var account = users.findByIdAndMillId(command.userId(), millId);
        if (account.isEmpty()) return Result.failure(ApplicationError.notFound("User", command.userId().value().toString()));
        if (mills.findById(millId).orElseThrow().getOwnerId().equals(command.userId()))
            return Result.failure(ApplicationError.validationError("Mill", "validation.mill.owner-admin.required"));
        var user = account.get();
        user.revokeMembership(millId);
        users.save(user);
        return Result.success(command.userId());
    }
}


package com.molinex.platform.iam.domain.model.aggregates;


import lombok.Getter;
import com.molinex.platform.iam.domain.model.valueobjects.AccountStatus;
import com.molinex.platform.iam.domain.model.valueobjects.EmailAddress;
import com.molinex.platform.iam.domain.model.valueobjects.PasswordHash;
import com.molinex.platform.iam.domain.model.valueobjects.Role;
import com.molinex.platform.iam.domain.model.valueobjects.UserId;
import com.molinex.platform.iam.domain.model.valueobjects.UserProfile;
import com.molinex.platform.iam.domain.model.valueobjects.MillId;
import com.molinex.platform.iam.domain.model.valueobjects.MillMembership;
import java.util.List;
import java.util.Optional;

import com.molinex.platform.iam.domain.model.events.UserAuthenticated;
import com.molinex.platform.shared.domain.model.aggregates.AbstractDomainAggregateRoot;

@Getter
public class User extends AbstractDomainAggregateRoot<User> {
    private UserId id;
    private EmailAddress email;
    private PasswordHash credential;
    private UserProfile profile;
    private List<MillMembership> memberships;
    private AccountStatus status;

    public User(UserId id, EmailAddress email, PasswordHash credential, UserProfile profile, List<MillMembership> memberships,
            AccountStatus status) {
        this.id = id;
        if (email == null) throw new IllegalArgumentException("validation.email-address.required");
        if (credential == null) throw new IllegalArgumentException("validation.user.credential.required");
        if (profile == null) throw new IllegalArgumentException("validation.user.profile.required");
        if (memberships == null || memberships.stream().anyMatch(java.util.Objects::isNull)
                || memberships.stream().map(MillMembership::millId).distinct().count() != memberships.size())
            throw new IllegalArgumentException("validation.membership.unique");
        if (status == null) throw new IllegalArgumentException("validation.status.required");

        this.email = email;
        this.credential = credential;
        this.profile = profile;
        this.memberships = List.copyOf(memberships);
        this.status = status;
    }

    public void assignId(UserId id) {
        if (this.id != null && !this.id.equals(id)) throw new IllegalArgumentException("validation.identity.immutable");
        if (id == null) throw new IllegalArgumentException("validation.identity.required"); this.id = id;
    }

    public void onAuthenticated() {
        registerDomainEvent(new UserAuthenticated(id.value()));
    }

    public void onRegistered() {
        registerDomainEvent(new com.molinex.platform.iam.domain.model.events.UserRegistered(id.value()));
    }

    public void updateProfile(UserProfile profile) {
        if (profile == null) throw new IllegalArgumentException("validation.user.profile.required"); this.profile = profile;
        registerDomainEvent(new com.molinex.platform.iam.domain.model.events.UserProfileUpdated(id.value()));
    }

    public Optional<Role> roleIn(MillId millId) {
        if (millId == null) throw new IllegalArgumentException("validation.mill.id.positive");
        return memberships.stream().filter(m -> m.millId().equals(millId)).map(MillMembership::role).findFirst();
    }

    public void grantMembership(MillId millId, Role role) {
        if (id == null) throw new IllegalStateException("validation.identity.required");
        if (roleIn(millId).isPresent()) throw new IllegalArgumentException("validation.membership.unique");
        var copy = new java.util.ArrayList<>(memberships);
        copy.add(new MillMembership(millId, role));
        memberships = List.copyOf(copy);
        registerDomainEvent(new com.molinex.platform.iam.domain.model.events.UserMembershipGranted(id.value(), millId.value(), role));
    }

    public void changeRole(MillId millId, Role role) {
        if (role == null) throw new IllegalArgumentException("validation.user.role.required");
        var previous = roleIn(millId).orElseThrow(() -> new IllegalArgumentException("validation.membership.required"));
        if (previous == role) return;
        memberships = memberships.stream().map(m -> m.millId().equals(millId) ? new MillMembership(millId, role) : m).toList();
        registerDomainEvent(new com.molinex.platform.iam.domain.model.events.UserRoleChanged(id.value(), millId.value(), previous, role));
    }

    public void revokeMembership(MillId millId) {
        if (roleIn(millId).isEmpty()) throw new IllegalArgumentException("validation.membership.required");
        memberships = memberships.stream().filter(m -> !m.millId().equals(millId)).toList();
        registerDomainEvent(new com.molinex.platform.iam.domain.model.events.UserMembershipRevoked(id.value(), millId.value()));
    }
}

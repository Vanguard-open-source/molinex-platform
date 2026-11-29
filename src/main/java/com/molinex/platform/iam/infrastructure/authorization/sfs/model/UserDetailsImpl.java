package com.molinex.platform.iam.infrastructure.authorization.sfs.model;

import com.molinex.platform.iam.domain.model.aggregates.User;
import com.molinex.platform.iam.domain.model.valueobjects.AccountStatus;
import com.molinex.platform.iam.domain.model.valueobjects.MillId;
import java.util.Optional;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/** Spring Security adapter for IAM; the JWT subject remains the existing numeric user ID. */
public final class UserDetailsImpl implements UserDetails {
    private final String subject;
    private final String password;
    private final AccountStatus status;
    private final List<GrantedAuthority> authorities;
    private final User account;

    private UserDetailsImpl(User user, Long millId) {
        account = user;
        subject = user.getId().value().toString();
        password = user.getCredential().value();
        status = user.getStatus();
        authorities = millId == null ? List.of() : user.roleIn(new MillId(millId))
                .<List<GrantedAuthority>>map(role -> List.of(new SimpleGrantedAuthority("ROLE_" + role.name())))
                .orElse(List.of());
    }

    public static UserDetailsImpl build(User user) {
        return new UserDetailsImpl(user, null);
    }

    public Optional<UserDetailsImpl> selectMill(Long millId) {
        return account.roleIn(new MillId(millId)).map(role -> new UserDetailsImpl(account, millId));
    }

    @Override public String getUsername() { return subject; }
    @Override public String getPassword() { return password; }
    @Override public Collection<? extends GrantedAuthority> getAuthorities() { return authorities; }
    @Override public boolean isAccountNonExpired() { return true; }
    @Override public boolean isAccountNonLocked() { return status != AccountStatus.LOCKED; }
    @Override public boolean isCredentialsNonExpired() { return true; }
    @Override public boolean isEnabled() { return status == AccountStatus.ACTIVE; }
}

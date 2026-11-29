package com.molinex.platform.iam.infrastructure.authorization.sfs.pipeline;

import com.molinex.platform.iam.application.internal.outboundservices.tokens.TokenService;
import com.molinex.platform.iam.infrastructure.authorization.sfs.model.UsernamePasswordAuthenticationTokenBuilder;
import com.molinex.platform.iam.infrastructure.authorization.sfs.model.UserDetailsImpl;
import com.molinex.platform.iam.domain.repositories.MillRepository;
import com.molinex.platform.iam.domain.model.valueobjects.MillId;
import com.molinex.platform.iam.domain.model.valueobjects.MillStatus;
import com.molinex.platform.shared.infrastructure.tenancy.MillContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/** Re-establishes identity for this request from a signed, unexpired JWT and a current active account. */
public class BearerAuthorizationRequestFilter extends OncePerRequestFilter {
    private final TokenService tokens;
    private final UserDetailsService users;
    private final MillRepository mills;

    public BearerAuthorizationRequestFilter(TokenService tokens, UserDetailsService users, MillRepository mills) {
        this.tokens = tokens;
        this.users = users;
        this.mills = mills;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        try (var previousScope = MillContext.open(null)) {
        Long selectedMillId = null;
        var header = request.getHeader("Authorization");
        if (SecurityContextHolder.getContext().getAuthentication() == null
                && header != null && header.regionMatches(true, 0, "Bearer ", 0, 7)) {
            var token = header.substring(7).trim();
            if (!token.isEmpty()) {
                try {
                    var principal = tokens.validate(token);
                    if (principal.isPresent()) {
                        var identity = users.loadUserByUsername(principal.get().subject().toString());
                        var user = identity;
                        Long millId = principal.get().millId();
                        if (millId != null) {
                            var mill = mills.findById(new MillId(millId));
                            if (!(identity instanceof UserDetailsImpl details) || mill.isEmpty()
                                    || mill.get().getStatus() != MillStatus.ACTIVE)
                                throw new UsernameNotFoundException("Mill access was not found");
                            user = details.selectMill(millId).orElseThrow(() -> new UsernameNotFoundException("Mill access was not found"));
                        }
                        if (user.isEnabled() && user.isAccountNonLocked()
                                && user.isAccountNonExpired() && user.isCredentialsNonExpired()) {
                            var context = SecurityContextHolder.createEmptyContext();
                            context.setAuthentication(UsernamePasswordAuthenticationTokenBuilder.build(user, request));
                            SecurityContextHolder.setContext(context);
                            selectedMillId = millId;
                        }
                    }
                } catch (UsernameNotFoundException | IllegalArgumentException ex) {
                    SecurityContextHolder.clearContext();
                }
            }
        }
        try (var selectedScope = MillContext.open(selectedMillId)) {
            chain.doFilter(request, response);
        }
        } finally {
            SecurityContextHolder.clearContext();
        }
    }
}

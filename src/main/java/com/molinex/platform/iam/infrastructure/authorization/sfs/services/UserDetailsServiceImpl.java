package com.molinex.platform.iam.infrastructure.authorization.sfs.services;

import com.molinex.platform.iam.domain.model.valueobjects.UserId;
import com.molinex.platform.iam.domain.repositories.UserRepository;
import com.molinex.platform.iam.infrastructure.authorization.sfs.model.UserDetailsImpl;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service("defaultUserDetailsService")
public class UserDetailsServiceImpl implements UserDetailsService {
    private final UserRepository users;

    public UserDetailsServiceImpl(UserRepository users) {
        this.users = users;
    }

    @Override
    public UserDetails loadUserByUsername(String subject) throws UsernameNotFoundException {
        final UserId id;
        try {
            id = new UserId(Integer.valueOf(subject));
        } catch (IllegalArgumentException ex) {
            throw new UsernameNotFoundException("Account was not found");
        }
        return users.findById(id).map(UserDetailsImpl::build)
                .orElseThrow(() -> new UsernameNotFoundException("Account was not found"));
    }
}

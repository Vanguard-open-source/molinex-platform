package com.molinex.platform.iam.application.acl;
import com.molinex.platform.iam.interfaces.acl.CustomerIdentityFacade;
import com.molinex.platform.iam.domain.repositories.UserRepository;
import com.molinex.platform.iam.domain.model.valueobjects.EmailAddress;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
@Service @RequiredArgsConstructor
public class CustomerIdentityFacadeImpl implements CustomerIdentityFacade {
 private final UserRepository users;
 public boolean emailExists(String email){return users.existsByEmail(new EmailAddress(email));}
}

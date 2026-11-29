package com.molinex.platform.commercial.application.internal.outboundservices.acl;
import com.molinex.platform.iam.interfaces.acl.CustomerIdentityFacade;
import org.springframework.stereotype.Component;
import lombok.RequiredArgsConstructor;
@Component @RequiredArgsConstructor
public class PurchaseCustomerAccess {
 private final CustomerIdentityFacade identity;
 public boolean exists(String email){return identity.emailExists(email);}
}

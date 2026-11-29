package com.molinex.platform.assets.application.internal.outboundservices.acl;
import com.molinex.platform.commercial.interfaces.acl.CommercialContextFacade;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
/** Consumer-side ACL translating this context's capabilities into commercial feature codes. */
@Service @RequiredArgsConstructor
public class AssetSubscriptionAccess {
    private final CommercialContextFacade commercial;
    public boolean maintenance() { return commercial.hasActiveFeature("MAINTENANCE_MANAGEMENT"); }
}


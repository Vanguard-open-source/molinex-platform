package com.molinex.platform.intelligence.application.internal.outboundservices.acl;
import com.molinex.platform.commercial.interfaces.acl.CommercialContextFacade;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
/** Consumer-side ACL translating this context's capabilities into commercial feature codes. */
@Service @RequiredArgsConstructor
public class IntelligenceSubscriptionAccess {
    private final CommercialContextFacade commercial;
    public boolean readings() { return commercial.hasActiveFeature("OPERATIONAL_DASHBOARD"); }
    public boolean alerts() { return commercial.hasActiveFeature("ALERTS_AND_RECOMMENDATIONS"); }
}


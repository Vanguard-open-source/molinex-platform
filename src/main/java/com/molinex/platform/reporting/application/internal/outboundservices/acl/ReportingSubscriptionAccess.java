package com.molinex.platform.reporting.application.internal.outboundservices.acl;
import com.molinex.platform.commercial.interfaces.acl.CommercialContextFacade;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
/** Consumer-side ACL translating this context's capabilities into commercial feature codes. */
@Service @RequiredArgsConstructor
public class ReportingSubscriptionAccess {
    private final CommercialContextFacade commercial;
    public boolean dashboard() { return commercial.hasActiveFeature("OPERATIONAL_DASHBOARD"); }
    public boolean reports() { return commercial.hasActiveFeature("ADVANCED_REPORTS"); }
    public boolean trends() { return commercial.hasActiveFeature("OPERATIONAL_TRENDS"); }
}


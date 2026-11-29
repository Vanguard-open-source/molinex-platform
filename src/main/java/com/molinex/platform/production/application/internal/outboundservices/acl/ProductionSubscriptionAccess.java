package com.molinex.platform.production.application.internal.outboundservices.acl;
import com.molinex.platform.commercial.interfaces.acl.CommercialContextFacade;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
/** Consumer-side ACL translating this context's capabilities into commercial feature codes. */
@Service @RequiredArgsConstructor
public class ProductionSubscriptionAccess {
    private final CommercialContextFacade commercial;
    public boolean productionRecords() { return commercial.hasActiveFeature("PRODUCTION_RECORDS"); }
    public boolean traceability() { return commercial.hasActiveFeature("LOT_TRACEABILITY"); }
}


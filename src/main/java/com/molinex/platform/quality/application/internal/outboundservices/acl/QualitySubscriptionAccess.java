package com.molinex.platform.quality.application.internal.outboundservices.acl;
import com.molinex.platform.commercial.interfaces.acl.CommercialContextFacade;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
/** Consumer-side ACL translating this context's capabilities into commercial feature codes. */
@Service @RequiredArgsConstructor
public class QualitySubscriptionAccess {
    private final CommercialContextFacade commercial;
    public boolean qualityIndicators() { return commercial.hasActiveFeature("QUALITY_INDICATORS"); }
}


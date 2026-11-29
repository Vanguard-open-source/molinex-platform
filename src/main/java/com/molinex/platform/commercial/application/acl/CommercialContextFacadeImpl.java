package com.molinex.platform.commercial.application.acl;
import com.molinex.platform.commercial.interfaces.acl.CommercialContextFacade;
import com.molinex.platform.commercial.application.queryservices.SubscriptionAccessQueryService;
import com.molinex.platform.commercial.domain.model.queries.CheckSubscriptionFeatureQuery;
import com.molinex.platform.commercial.domain.model.valueobjects.PlanFeature;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
@Service @RequiredArgsConstructor
public class CommercialContextFacadeImpl implements CommercialContextFacade {
    private final SubscriptionAccessQueryService queries;
    public boolean hasActiveFeature(String featureCode) {
        if(featureCode==null)return false;
        PlanFeature feature;
        try { feature=PlanFeature.valueOf(featureCode); }
        catch(IllegalArgumentException ex) { return false; }
        return queries.handle(new CheckSubscriptionFeatureQuery(feature));
    }
}

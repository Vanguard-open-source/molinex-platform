package com.molinex.platform.commercial.application.internal.queryservices;
import com.molinex.platform.commercial.application.queryservices.PlanPurchaseQueryService;
import com.molinex.platform.commercial.domain.model.aggregates.PlanPurchase;
import com.molinex.platform.commercial.domain.model.queries.GetPlanPurchaseQuery;
import com.molinex.platform.commercial.domain.model.valueobjects.PurchaseRecoveryToken;
import com.molinex.platform.commercial.domain.repositories.PlanPurchaseRepository;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import java.util.Optional;
@Service @RequiredArgsConstructor
public class PlanPurchaseQueryServiceImpl implements PlanPurchaseQueryService {
 private final PlanPurchaseRepository purchases;
 public Optional<PlanPurchase> handle(GetPlanPurchaseQuery q){
  if(!PurchaseRecoveryToken.isValid(q.token()))return Optional.empty();
  return purchases.find(q.id()).filter(p->new PurchaseRecoveryToken(q.token()).matchesHash(p.getTokenHash()));
 }
}

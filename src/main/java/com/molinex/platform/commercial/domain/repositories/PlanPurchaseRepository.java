package com.molinex.platform.commercial.domain.repositories;
import com.molinex.platform.commercial.domain.model.aggregates.PlanPurchase;
import java.util.*;
public interface PlanPurchaseRepository {
 Optional<PlanPurchase> find(UUID id);
 Optional<PlanPurchase> lock(UUID id);
 PlanPurchase save(PlanPurchase purchase);
}

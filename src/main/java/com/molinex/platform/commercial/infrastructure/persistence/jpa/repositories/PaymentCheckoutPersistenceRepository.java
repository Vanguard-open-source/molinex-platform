package com.molinex.platform.commercial.infrastructure.persistence.jpa.repositories;
import com.molinex.platform.commercial.infrastructure.persistence.jpa.entities.PaymentCheckoutPersistenceEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface PaymentCheckoutPersistenceRepository extends JpaRepository<PaymentCheckoutPersistenceEntity,String> {
    Optional<PaymentCheckoutPersistenceEntity> findByMillIdAndSubscriptionId(Long millId, Long subscriptionId);
}

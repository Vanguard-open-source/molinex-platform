package com.molinex.platform.commercial.infrastructure.persistence.jpa.repositories;
import com.molinex.platform.commercial.infrastructure.persistence.jpa.entities.PaymentEventReceiptPersistenceEntity;
import org.springframework.data.jpa.repository.JpaRepository;
public interface PaymentEventReceiptPersistenceRepository extends JpaRepository<PaymentEventReceiptPersistenceEntity,String> {}

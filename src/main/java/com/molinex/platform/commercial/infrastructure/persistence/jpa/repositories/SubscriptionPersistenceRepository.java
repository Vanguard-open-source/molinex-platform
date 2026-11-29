package com.molinex.platform.commercial.infrastructure.persistence.jpa.repositories;
import com.molinex.platform.commercial.infrastructure.persistence.jpa.entities.SubscriptionPersistenceEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
public interface SubscriptionPersistenceRepository extends JpaRepository<SubscriptionPersistenceEntity, Long> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select s from SubscriptionPersistenceEntity s where s.id = :id")
    Optional<SubscriptionPersistenceEntity> findForUpdate(@org.springframework.data.repository.query.Param("id") Long id);
    Optional<SubscriptionPersistenceEntity> findByCurrentSlot(Integer currentSlot);
    List<SubscriptionPersistenceEntity> findAllByOrderByRequestedAtDescIdDesc();
}


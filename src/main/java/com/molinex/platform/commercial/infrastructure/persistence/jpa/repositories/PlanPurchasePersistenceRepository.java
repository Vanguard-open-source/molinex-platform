package com.molinex.platform.commercial.infrastructure.persistence.jpa.repositories;
import com.molinex.platform.commercial.infrastructure.persistence.jpa.entities.PlanPurchasePersistenceEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
public interface PlanPurchasePersistenceRepository extends JpaRepository<PlanPurchasePersistenceEntity,Long> {
 Optional<PlanPurchasePersistenceEntity> findByPublicId(String id);
 @Lock(LockModeType.PESSIMISTIC_WRITE)
 @Query("select p from PlanPurchasePersistenceEntity p where p.publicId=:id")
 Optional<PlanPurchasePersistenceEntity> lockByPublicId(@Param("id") String id);
}

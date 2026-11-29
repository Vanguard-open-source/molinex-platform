package com.molinex.platform.iam.infrastructure.persistence.jpa.repositories;
import com.molinex.platform.iam.infrastructure.persistence.jpa.entities.MillPersistenceEntity;
import com.molinex.platform.iam.domain.model.valueobjects.MillStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface MillPersistenceRepository extends JpaRepository<MillPersistenceEntity, Long> {
    List<MillPersistenceEntity> findByStatusOrderByIdAsc(MillStatus status);
}


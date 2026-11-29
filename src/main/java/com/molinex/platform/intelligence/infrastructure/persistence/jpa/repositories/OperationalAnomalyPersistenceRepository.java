package com.molinex.platform.intelligence.infrastructure.persistence.jpa.repositories;
import com.molinex.platform.intelligence.infrastructure.persistence.jpa.entities.OperationalAnomalyPersistenceEntity;
import org.springframework.data.jpa.repository.JpaRepository;
public interface OperationalAnomalyPersistenceRepository extends JpaRepository<OperationalAnomalyPersistenceEntity, Long> { java.util.Optional<OperationalAnomalyPersistenceEntity> findByReading_Id(Long id); }

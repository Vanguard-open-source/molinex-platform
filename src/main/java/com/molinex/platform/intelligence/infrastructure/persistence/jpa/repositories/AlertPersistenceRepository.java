package com.molinex.platform.intelligence.infrastructure.persistence.jpa.repositories;
import com.molinex.platform.intelligence.infrastructure.persistence.jpa.entities.AlertPersistenceEntity;
import org.springframework.data.jpa.repository.JpaRepository;
public interface AlertPersistenceRepository extends JpaRepository<AlertPersistenceEntity, Long> { java.util.Optional<AlertPersistenceEntity> findByAnomaly_Id(Long id); }

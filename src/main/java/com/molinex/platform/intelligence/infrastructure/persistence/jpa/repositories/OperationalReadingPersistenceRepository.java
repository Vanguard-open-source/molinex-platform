package com.molinex.platform.intelligence.infrastructure.persistence.jpa.repositories;
import com.molinex.platform.intelligence.infrastructure.persistence.jpa.entities.OperationalReadingPersistenceEntity;
import org.springframework.data.jpa.repository.JpaRepository;
public interface OperationalReadingPersistenceRepository extends JpaRepository<OperationalReadingPersistenceEntity, Long> {  }

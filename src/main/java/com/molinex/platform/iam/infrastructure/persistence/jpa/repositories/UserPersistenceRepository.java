package com.molinex.platform.iam.infrastructure.persistence.jpa.repositories;

import java.util.Optional;
import java.util.List;
import org.springframework.data.jpa.repository.Query;

import com.molinex.platform.iam.domain.model.valueobjects.EmailAddress;

import org.springframework.data.jpa.repository.JpaRepository;
import com.molinex.platform.iam.infrastructure.persistence.jpa.entities.UserPersistenceEntity;

public interface UserPersistenceRepository extends JpaRepository<UserPersistenceEntity, Integer> {
    boolean existsByEmail(EmailAddress email);

    Optional<UserPersistenceEntity> findByEmail(EmailAddress email);
    @Query("select distinct u from UserPersistenceEntity u join u.memberships m where m.millId = :millId order by u.id")
    List<UserPersistenceEntity> findAllByMillId(Long millId);
    @Query("select u from UserPersistenceEntity u join u.memberships m where u.id = :id and m.millId = :millId")
    Optional<UserPersistenceEntity> findByIdAndMillId(Integer id, Long millId);
}

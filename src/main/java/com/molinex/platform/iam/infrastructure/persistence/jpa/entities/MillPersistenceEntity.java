package com.molinex.platform.iam.infrastructure.persistence.jpa.entities;

import com.molinex.platform.iam.domain.model.valueobjects.MillStatus;
import com.molinex.platform.shared.infrastructure.persistence.jpa.entities.AuditableAbstractPersistenceEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity @Table(name = "mills") @Getter @Setter @NoArgsConstructor
public class MillPersistenceEntity extends AuditableAbstractPersistenceEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, length = 150) private String name;
    @Column(nullable = false, length = 150) private String companyName;
    @Column(nullable = false, updatable = false) private Integer ownerId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private MillStatus status;
}


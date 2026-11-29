package com.molinex.platform.iam.infrastructure.persistence.jpa.entities;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import com.molinex.platform.iam.domain.model.valueobjects.AccountStatus;
import com.molinex.platform.iam.domain.model.valueobjects.EmailAddress;
import com.molinex.platform.iam.domain.model.valueobjects.PasswordHash;
import com.molinex.platform.iam.domain.model.valueobjects.Role;
import com.molinex.platform.iam.domain.model.valueobjects.UserProfile;
import com.molinex.platform.iam.infrastructure.persistence.jpa.embeddables.MillMembershipPersistenceEmbeddable;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import java.util.Set;
import java.util.LinkedHashSet;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import com.molinex.platform.iam.infrastructure.persistence.jpa.converters.EmailAddressPersistenceConverter;
import com.molinex.platform.iam.infrastructure.persistence.jpa.converters.PasswordHashPersistenceConverter;
import com.molinex.platform.iam.infrastructure.persistence.jpa.converters.UserProfilePersistenceConverter;

import com.molinex.platform.shared.infrastructure.persistence.jpa.entities.AuditableAbstractPersistenceEntity;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
public class UserPersistenceEntity extends AuditableAbstractPersistenceEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    @Convert(converter = EmailAddressPersistenceConverter.class)
    @Column(nullable = false, unique = true, length = 254)
    private EmailAddress email;
    @Convert(converter = PasswordHashPersistenceConverter.class)
    @Column(nullable = false)
    private PasswordHash credential;
    @Convert(converter = UserProfilePersistenceConverter.class)
    @Column(nullable = false, length = 150)
    private UserProfile profile;
    @Version
    private Long version;
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_memberships", joinColumns = @JoinColumn(name = "user_id"),
            uniqueConstraints = @UniqueConstraint(name = "uk_user_membership_mill", columnNames = {"user_id", "mill_id"}))
    private Set<MillMembershipPersistenceEmbeddable> memberships = new LinkedHashSet<>();
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AccountStatus status;
}

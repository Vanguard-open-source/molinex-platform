package com.molinex.platform.iam.infrastructure.persistence.jpa.embeddables;
import com.molinex.platform.iam.domain.model.valueobjects.Role;
import jakarta.persistence.*;
import lombok.*;
@Embeddable @Getter @Setter @NoArgsConstructor @AllArgsConstructor @EqualsAndHashCode
public class MillMembershipPersistenceEmbeddable {
    @Column(name = "mill_id", nullable = false) private Long millId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) private Role role;
}


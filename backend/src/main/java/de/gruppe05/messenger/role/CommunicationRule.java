package de.gruppe05.messenger.role;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * Kommunikationsberechtigung: "Rolle {@code fromRole} darf Rolle {@code toRole} direkt anschreiben"
 * – eingeschränkt durch {@link CommunicationScope}.
 *
 * Beispiel: PARENT -> STUDENT mit OWN_CHILDREN = Eltern dürfen nur ihre eigenen Kinder anschreiben.
 */
@Entity
@Table(name = "communication_rules",
        uniqueConstraints = @UniqueConstraint(columnNames = {"from_role_id", "to_role_id"}))
public class CommunicationRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "from_role_id", nullable = false)
    private Role fromRole;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "to_role_id", nullable = false)
    private Role toRole;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private CommunicationScope scope;

    protected CommunicationRule() {
    }

    public CommunicationRule(Role fromRole, Role toRole, CommunicationScope scope) {
        this.fromRole = fromRole;
        this.toRole = toRole;
        this.scope = scope;
    }

    public Long getId() {
        return id;
    }

    public Role getFromRole() {
        return fromRole;
    }

    public Role getToRole() {
        return toRole;
    }

    public CommunicationScope getScope() {
        return scope;
    }

    public void setScope(CommunicationScope scope) {
        this.scope = scope;
    }
}

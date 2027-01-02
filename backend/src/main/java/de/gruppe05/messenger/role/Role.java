package de.gruppe05.messenger.role;

import java.util.HashSet;
import java.util.Set;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

/**
 * Rolle wie ADMIN, TEACHER, PARENT, STUDENT. Weitere Rollen können in der App angelegt werden.
 */
@Entity
@Table(name = "roles")
public class Role {

    /** Technischer Name der Admin-Rolle – sie kann nicht gelöscht werden. */
    public static final String ADMIN = "ADMIN";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Technischer Name, z.B. "TEACHER" */
    @Column(nullable = false, unique = true, length = 50)
    private String name;

    /** Anzeigename in der App, z.B. "Lehrkraft" */
    @Column(nullable = false, length = 100)
    private String displayName;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "role_permissions", joinColumns = @JoinColumn(name = "role_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "permission", length = 50, nullable = false)
    private Set<Permission> permissions = new HashSet<>();

    protected Role() {
    }

    public Role(String name, String displayName, Set<Permission> permissions) {
        this.name = name;
        this.displayName = displayName;
        this.permissions = new HashSet<>(permissions);
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public Set<Permission> getPermissions() {
        return permissions;
    }

    public void setPermissions(Set<Permission> permissions) {
        this.permissions.clear();
        this.permissions.addAll(permissions);
    }

    public boolean has(Permission permission) {
        return permissions.contains(permission);
    }
}

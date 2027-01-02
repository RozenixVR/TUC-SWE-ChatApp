package de.gruppe05.messenger.user;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

import de.gruppe05.messenger.role.Role;
import de.gruppe05.messenger.school.SchoolClass;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Benutzerkonto. Tabelle heißt "users", weil "user" in PostgreSQL reserviert ist.
 */
@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(nullable = false, length = 100)
    private String passwordHash;

    @Column(nullable = false, length = 100)
    private String firstName;

    @Column(nullable = false, length = 100)
    private String lastName;

    /** Rolle des Benutzers (bei frisch registrierten Konten noch leer). */
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "role_id")
    private Role role;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UserStatus status;

    /** Wird bei Logout/Sperre/Passwortänderung erhöht -> alte Tokens werden ungültig. */
    @Column(nullable = false)
    private int tokenVersion = 0;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    /** Eltern-Kind-Beziehung: dieser Benutzer ist Elternteil von ... */
    @ManyToMany
    @JoinTable(name = "parent_child",
            joinColumns = @JoinColumn(name = "parent_id"),
            inverseJoinColumns = @JoinColumn(name = "child_id"))
    private Set<User> children = new HashSet<>();

    /** Gegenrichtung: Eltern dieses Benutzers. */
    @ManyToMany(mappedBy = "children")
    private Set<User> parents = new HashSet<>();

    /** Klassen, in denen der Benutzer Mitglied ist (Schüler und Lehrkräfte). */
    @ManyToMany(mappedBy = "members")
    private Set<SchoolClass> schoolClasses = new HashSet<>();

    protected User() {
    }

    public User(String username, String passwordHash, String firstName, String lastName,
                Role role, UserStatus status) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.firstName = firstName;
        this.lastName = lastName;
        this.role = role;
        this.status = status;
    }

    public String getFullName() {
        return firstName + " " + lastName;
    }

    public void invalidateTokens() {
        tokenVersion++;
    }

    public Long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public UserStatus getStatus() {
        return status;
    }

    public void setStatus(UserStatus status) {
        this.status = status;
    }

    public boolean isActive() {
        return status == UserStatus.ACTIVE;
    }

    public int getTokenVersion() {
        return tokenVersion;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Set<User> getChildren() {
        return children;
    }

    public Set<User> getParents() {
        return parents;
    }

    public Set<SchoolClass> getSchoolClasses() {
        return schoolClasses;
    }
}

package de.gruppe05.messenger.school;

import java.util.HashSet;
import java.util.Set;

import de.gruppe05.messenger.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;

/**
 * Schulklasse, z.B. "5a". Mitglieder sind Schüler und Lehrkräfte dieser Klasse.
 * Wird für die Kommunikationsregeln benötigt (z.B. Lehrkraft -> Schüler der eigenen Klasse).
 */
@Entity
@Table(name = "school_classes")
public class SchoolClass {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String name;

    @ManyToMany
    @JoinTable(name = "school_class_members",
            joinColumns = @JoinColumn(name = "class_id"),
            inverseJoinColumns = @JoinColumn(name = "user_id"))
    private Set<User> members = new HashSet<>();

    protected SchoolClass() {
    }

    public SchoolClass(String name) {
        this.name = name;
    }

    public void addMember(User user) {
        members.add(user);
        user.getSchoolClasses().add(this);
    }

    public void removeMember(User user) {
        members.remove(user);
        user.getSchoolClasses().remove(this);
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Set<User> getMembers() {
        return members;
    }
}

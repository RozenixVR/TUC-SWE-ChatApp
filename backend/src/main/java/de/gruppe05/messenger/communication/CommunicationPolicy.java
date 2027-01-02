package de.gruppe05.messenger.communication;

import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import de.gruppe05.messenger.role.CommunicationRule;
import de.gruppe05.messenger.role.CommunicationRuleRepository;
import de.gruppe05.messenger.school.SchoolClass;
import de.gruppe05.messenger.user.User;

/**
 * Zentrale Stelle für die Frage: "Darf Benutzer A Benutzer B anschreiben?"
 *
 * Grundlage sind die Kommunikationsregeln (Rolle -> Rolle + Einschränkung),
 * die der Schuladmin in der App pflegt.
 */
@Service
@Transactional(readOnly = true)
public class CommunicationPolicy {

    private final CommunicationRuleRepository ruleRepository;

    public CommunicationPolicy(CommunicationRuleRepository ruleRepository) {
        this.ruleRepository = ruleRepository;
    }

    /** Darf {@code sender} eine Unterhaltung mit {@code target} beginnen bzw. ihn zu einer Gruppe hinzufügen? */
    public boolean canInitiate(User sender, User target) {
        if (sender.getId().equals(target.getId())) {
            return false;
        }
        if (!sender.isActive() || !target.isActive() || sender.getRole() == null || target.getRole() == null) {
            return false;
        }
        return ruleRepository.findByFromRoleIdAndToRoleId(sender.getRole().getId(), target.getRole().getId())
                .map(rule -> matchesScope(rule, sender, target))
                .orElse(false);
    }

    /**
     * Dürfen zwei Benutzer (weiter) miteinander schreiben? Erlaubt, wenn mindestens einer
     * den anderen anschreiben darf – so kann z.B. ein Schüler einer Lehrkraft antworten.
     */
    public boolean canCommunicate(User a, User b) {
        return canInitiate(a, b) || canInitiate(b, a);
    }

    private boolean matchesScope(CommunicationRule rule, User sender, User target) {
        return switch (rule.getScope()) {
            case ANY -> true;
            case SAME_CLASS -> shareClass(sender, target);
            case OWN_CHILDREN -> containsId(sender.getChildren(), target);
            case OWN_PARENTS -> containsId(target.getChildren(), sender);
            case PARENTS_OF_CLASS -> target.getChildren().stream().anyMatch(child -> shareClass(sender, child));
            case TEACHERS_OF_CHILDREN -> sender.getChildren().stream().anyMatch(child -> shareClass(child, target));
        };
    }

    private boolean shareClass(User a, User b) {
        Set<Long> classesOfA = a.getSchoolClasses().stream().map(SchoolClass::getId).collect(Collectors.toSet());
        return b.getSchoolClasses().stream().anyMatch(c -> classesOfA.contains(c.getId()));
    }

    private boolean containsId(Set<User> users, User user) {
        return users.stream().anyMatch(u -> u.getId().equals(user.getId()));
    }
}

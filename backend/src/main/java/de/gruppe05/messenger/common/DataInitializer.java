package de.gruppe05.messenger.common;

import static de.gruppe05.messenger.role.CommunicationScope.ANY;
import static de.gruppe05.messenger.role.CommunicationScope.OWN_CHILDREN;
import static de.gruppe05.messenger.role.CommunicationScope.OWN_PARENTS;
import static de.gruppe05.messenger.role.CommunicationScope.PARENTS_OF_CLASS;
import static de.gruppe05.messenger.role.CommunicationScope.SAME_CLASS;
import static de.gruppe05.messenger.role.CommunicationScope.TEACHERS_OF_CHILDREN;

import java.util.EnumSet;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import de.gruppe05.messenger.role.CommunicationRule;
import de.gruppe05.messenger.role.CommunicationRuleRepository;
import de.gruppe05.messenger.role.CommunicationScope;
import de.gruppe05.messenger.role.Permission;
import de.gruppe05.messenger.role.Role;
import de.gruppe05.messenger.role.RoleRepository;
import de.gruppe05.messenger.school.SchoolClass;
import de.gruppe05.messenger.school.SchoolClassRepository;
import de.gruppe05.messenger.user.User;
import de.gruppe05.messenger.user.UserRepository;
import de.gruppe05.messenger.user.UserStatus;

/**
 * Legt beim ersten Start die Standard-Rollen, Kommunikationsregeln und einen Admin an.
 * Alles kann danach in der App vom Schuladmin angepasst werden.
 */
@Component
public class DataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final RoleRepository roleRepository;
    private final CommunicationRuleRepository ruleRepository;
    private final UserRepository userRepository;
    private final SchoolClassRepository classRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminUsername;
    private final String adminPassword;
    private final boolean demoData;

    public DataInitializer(RoleRepository roleRepository,
                           CommunicationRuleRepository ruleRepository,
                           UserRepository userRepository,
                           SchoolClassRepository classRepository,
                           PasswordEncoder passwordEncoder,
                           @Value("${messenger.bootstrap-admin.username}") String adminUsername,
                           @Value("${messenger.bootstrap-admin.password}") String adminPassword,
                           @Value("${messenger.demo-data}") boolean demoData) {
        this.roleRepository = roleRepository;
        this.ruleRepository = ruleRepository;
        this.userRepository = userRepository;
        this.classRepository = classRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminUsername = adminUsername;
        this.adminPassword = adminPassword;
        this.demoData = demoData;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (roleRepository.count() == 0) {
            createDefaultRolesAndRules();
        }
        if (userRepository.count() == 0) {
            Role adminRole = roleRepository.findByName(Role.ADMIN).orElseThrow();
            userRepository.save(new User(adminUsername, passwordEncoder.encode(adminPassword),
                    "Schul", "Admin", adminRole, UserStatus.ACTIVE));
            log.warn("Admin-Konto '{}' angelegt – bitte Passwort nach dem ersten Login ändern!", adminUsername);
            if (demoData) {
                createDemoData();
            }
        }
    }

    private void createDefaultRolesAndRules() {
        Role admin = roleRepository.save(new Role(Role.ADMIN, "Schuladministration",
                EnumSet.allOf(Permission.class)));
        Role teacher = roleRepository.save(new Role("TEACHER", "Lehrkraft",
                EnumSet.of(Permission.DIRECT_MESSAGE, Permission.GROUP_CREATE, Permission.CHANNEL_CREATE)));
        Role parent = roleRepository.save(new Role("PARENT", "Elternteil",
                EnumSet.of(Permission.DIRECT_MESSAGE)));
        Role student = roleRepository.save(new Role("STUDENT", "Schüler/in",
                EnumSet.of(Permission.DIRECT_MESSAGE)));

        // Wer darf wen direkt anschreiben?
        rule(admin, admin, ANY);
        rule(admin, teacher, ANY);
        rule(admin, parent, ANY);
        rule(admin, student, ANY);

        rule(teacher, admin, ANY);
        rule(teacher, teacher, ANY);
        rule(teacher, student, SAME_CLASS);          // nur Schüler der eigenen Klassen
        rule(teacher, parent, PARENTS_OF_CLASS);     // Eltern von Schülern der eigenen Klassen

        rule(parent, admin, ANY);
        rule(parent, student, OWN_CHILDREN);         // nur die eigenen Kinder
        rule(parent, teacher, TEACHERS_OF_CHILDREN); // Lehrkräfte der eigenen Kinder

        rule(student, parent, OWN_PARENTS);
        rule(student, teacher, SAME_CLASS);
        rule(student, student, SAME_CLASS);

        log.info("Standard-Rollen und Kommunikationsregeln angelegt");
    }

    private void rule(Role from, Role to, CommunicationScope scope) {
        ruleRepository.save(new CommunicationRule(from, to, scope));
    }

    /** Beispieldaten zum Ausprobieren (DEMO_DATA=true). Passwort jeweils "Passwort123". */
    private void createDemoData() {
        String password = passwordEncoder.encode("Passwort123");
        Role teacherRole = roleRepository.findByName("TEACHER").orElseThrow();
        Role studentRole = roleRepository.findByName("STUDENT").orElseThrow();
        Role parentRole = roleRepository.findByName("PARENT").orElseThrow();

        User teacher = userRepository.save(new User("lehrer", password, "Lena", "Lehrer", teacherRole, UserStatus.ACTIVE));
        User student = userRepository.save(new User("schueler", password, "Sam", "Schüler", studentRole, UserStatus.ACTIVE));
        User student2 = userRepository.save(new User("schueler2", password, "Mia", "Muster", studentRole, UserStatus.ACTIVE));
        User parent = userRepository.save(new User("eltern", password, "Eva", "Schüler", parentRole, UserStatus.ACTIVE));

        SchoolClass class5a = classRepository.save(new SchoolClass("5a"));
        class5a.addMember(teacher);
        class5a.addMember(student);
        class5a.addMember(student2);

        parent.getChildren().add(student);
        student.getParents().add(parent);

        log.info("Demo-Daten angelegt: lehrer / schueler / schueler2 / eltern (Passwort: Passwort123)");
    }
}

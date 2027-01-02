package de.gruppe05.messenger.school;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import de.gruppe05.messenger.common.ApiException;
import de.gruppe05.messenger.school.SchoolDtos.SchoolClassDto;
import de.gruppe05.messenger.user.User;
import de.gruppe05.messenger.user.UserDtos.UserDto;
import de.gruppe05.messenger.user.UserRepository;

/**
 * Klassen und Eltern-Kind-Zuordnungen (Recht CLASS_MANAGE).
 */
@Service
@Transactional
public class SchoolService {

    private final SchoolClassRepository classRepository;
    private final UserRepository userRepository;

    public SchoolService(SchoolClassRepository classRepository, UserRepository userRepository) {
        this.classRepository = classRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<SchoolClassDto> listClasses() {
        return classRepository.findAllByOrderByNameAsc().stream().map(SchoolClassDto::of).toList();
    }

    public SchoolClassDto createClass(String name) {
        String trimmed = name.trim();
        if (classRepository.existsByNameIgnoreCase(trimmed)) {
            throw ApiException.conflict("Klasse " + trimmed + " existiert bereits");
        }
        return SchoolClassDto.of(classRepository.save(new SchoolClass(trimmed)));
    }

    public SchoolClassDto renameClass(Long id, String name) {
        SchoolClass schoolClass = getClass(id);
        schoolClass.setName(name.trim());
        return SchoolClassDto.of(schoolClass);
    }

    public void deleteClass(Long id) {
        SchoolClass schoolClass = getClass(id);
        for (User member : Set.copyOf(schoolClass.getMembers())) {
            schoolClass.removeMember(member);
        }
        classRepository.delete(schoolClass);
    }

    /** Setzt die Klassen eines Benutzers (ersetzt die bisherigen). */
    public UserDto setClassesOfUser(Long userId, List<Long> classIds) {
        User user = getUser(userId);
        Set<Long> wanted = new HashSet<>(classIds);
        for (SchoolClass current : Set.copyOf(user.getSchoolClasses())) {
            if (!wanted.contains(current.getId())) {
                current.removeMember(user);
            }
        }
        for (Long classId : wanted) {
            getClass(classId).addMember(user);
        }
        return UserDto.of(user);
    }

    /** Setzt die Kinder eines Elternteils (ersetzt die bisherigen). */
    public UserDto setChildrenOfParent(Long parentId, List<Long> childIds) {
        User parent = getUser(parentId);
        if (childIds.contains(parentId)) {
            throw ApiException.badRequest("Ein Benutzer kann nicht sein eigenes Kind sein");
        }
        for (User oldChild : Set.copyOf(parent.getChildren())) {
            parent.getChildren().remove(oldChild);
            oldChild.getParents().remove(parent);
        }
        for (Long childId : new HashSet<>(childIds)) {
            User child = getUser(childId);
            parent.getChildren().add(child);
            child.getParents().add(parent);
        }
        return UserDto.of(parent);
    }

    private SchoolClass getClass(Long id) {
        return classRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Klasse nicht gefunden"));
    }

    private User getUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Benutzer nicht gefunden"));
    }
}

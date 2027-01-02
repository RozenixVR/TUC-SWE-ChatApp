package de.gruppe05.messenger.school;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import de.gruppe05.messenger.school.SchoolDtos.ClassRequest;
import de.gruppe05.messenger.school.SchoolDtos.IdsRequest;
import de.gruppe05.messenger.school.SchoolDtos.SchoolClassDto;
import de.gruppe05.messenger.user.UserDtos.UserDto;
import jakarta.validation.Valid;

/**
 * Klassen und Eltern-Kind-Zuordnungen. Grundlage für die Kommunikationsregeln.
 */
@RestController
@RequestMapping("/api/school")
@PreAuthorize("hasAuthority('CLASS_MANAGE')")
public class SchoolController {

    private final SchoolService schoolService;

    public SchoolController(SchoolService schoolService) {
        this.schoolService = schoolService;
    }

    @GetMapping("/classes")
    public List<SchoolClassDto> listClasses() {
        return schoolService.listClasses();
    }

    @PostMapping("/classes")
    @ResponseStatus(HttpStatus.CREATED)
    public SchoolClassDto createClass(@Valid @RequestBody ClassRequest request) {
        return schoolService.createClass(request.name());
    }

    @PutMapping("/classes/{id}")
    public SchoolClassDto renameClass(@PathVariable Long id, @Valid @RequestBody ClassRequest request) {
        return schoolService.renameClass(id, request.name());
    }

    @DeleteMapping("/classes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteClass(@PathVariable Long id) {
        schoolService.deleteClass(id);
    }

    /** Klassen eines Benutzers setzen: {"ids": [1, 2]} */
    @PutMapping("/users/{userId}/classes")
    public UserDto setClasses(@PathVariable Long userId, @Valid @RequestBody IdsRequest request) {
        return schoolService.setClassesOfUser(userId, request.ids());
    }

    /** Kinder eines Elternteils setzen: {"ids": [5, 6]} */
    @PutMapping("/users/{userId}/children")
    public UserDto setChildren(@PathVariable Long userId, @Valid @RequestBody IdsRequest request) {
        return schoolService.setChildrenOfParent(userId, request.ids());
    }
}

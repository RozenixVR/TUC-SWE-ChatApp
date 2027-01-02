package de.gruppe05.messenger.user;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import de.gruppe05.messenger.security.AuthUser;
import de.gruppe05.messenger.user.UserDtos.CreateUserRequest;
import de.gruppe05.messenger.user.UserDtos.PasswordRequest;
import de.gruppe05.messenger.user.UserDtos.UpdateUserRequest;
import de.gruppe05.messenger.user.UserDtos.UserDto;
import jakarta.validation.Valid;

/**
 * Benutzerverwaltung – nur für Rollen mit der Berechtigung USER_MANAGE (Schuladmin).
 */
@RestController
@RequestMapping("/api/users")
@PreAuthorize("hasAuthority('USER_MANAGE')")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    /** Alle Benutzer, optional gefiltert: /api/users?status=PENDING */
    @GetMapping
    public List<UserDto> list(@RequestParam(required = false) UserStatus status) {
        return userService.listUsers(status);
    }

    @GetMapping("/{id}")
    public UserDto get(@PathVariable Long id) {
        return userService.getUserDto(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserDto create(@Valid @RequestBody CreateUserRequest request) {
        return userService.createUser(request);
    }

    @PutMapping("/{id}")
    public UserDto update(@AuthenticationPrincipal AuthUser me,
                          @PathVariable Long id,
                          @Valid @RequestBody UpdateUserRequest request) {
        return userService.updateUser(me.id(), id, request);
    }

    @PutMapping("/{id}/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void setPassword(@PathVariable Long id, @Valid @RequestBody PasswordRequest request) {
        userService.setPassword(id, request.password());
    }
}

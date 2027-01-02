package de.gruppe05.messenger.auth;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import de.gruppe05.messenger.auth.AuthDtos.LoginRequest;
import de.gruppe05.messenger.auth.AuthDtos.LoginResponse;
import de.gruppe05.messenger.auth.AuthDtos.MeDto;
import de.gruppe05.messenger.auth.AuthDtos.MessageResponse;
import de.gruppe05.messenger.auth.AuthDtos.RegisterRequest;
import de.gruppe05.messenger.security.AuthUser;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public MessageResponse register(@Valid @RequestBody RegisterRequest request) {
        authService.register(request);
        return new MessageResponse("Registrierung erfolgreich. Dein Konto muss noch vom Schuladmin freigeschaltet werden.");
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@AuthenticationPrincipal AuthUser me) {
        authService.logout(me.id());
    }

    @GetMapping("/me")
    public MeDto me(@AuthenticationPrincipal AuthUser me) {
        return authService.me(me.id());
    }
}

package de.gruppe05.messenger.auth;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import de.gruppe05.messenger.auth.AuthDtos.LoginRequest;
import de.gruppe05.messenger.auth.AuthDtos.LoginResponse;
import de.gruppe05.messenger.auth.AuthDtos.MeDto;
import de.gruppe05.messenger.auth.AuthDtos.RegisterRequest;
import de.gruppe05.messenger.common.ApiException;
import de.gruppe05.messenger.security.JwtService;
import de.gruppe05.messenger.user.User;
import de.gruppe05.messenger.user.UserRepository;
import de.gruppe05.messenger.user.UserStatus;

/**
 * Registrierung, Anmeldung und Abmeldung.
 */
@Service
@Transactional
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    /**
     * Selbstregistrierung: Das Konto wird mit Status PENDING und ohne Rolle angelegt.
     * Ein Schuladmin weist anschließend die Rolle zu und schaltet es frei.
     */
    public void register(RegisterRequest request) {
        if (userRepository.existsByUsernameIgnoreCase(request.username())) {
            throw ApiException.conflict("Benutzername ist bereits vergeben");
        }
        User user = new User(request.username().trim(),
                passwordEncoder.encode(request.password()),
                request.firstName().trim(), request.lastName().trim(),
                null, UserStatus.PENDING);
        userRepository.save(user);
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByUsernameIgnoreCase(request.username().trim())
                .filter(u -> passwordEncoder.matches(request.password(), u.getPasswordHash()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Benutzername oder Passwort falsch"));

        switch (user.getStatus()) {
            case PENDING -> throw ApiException.forbidden("Dein Konto wurde noch nicht vom Schuladmin freigeschaltet");
            case DISABLED -> throw ApiException.forbidden("Dein Konto ist gesperrt");
            case ACTIVE -> {
                // weiter
            }
        }
        return new LoginResponse(jwtService.createToken(user), MeDto.of(user));
    }

    /** Abmelden: alle bisher ausgestellten Tokens dieses Benutzers werden ungültig. */
    public void logout(Long userId) {
        userRepository.findById(userId).ifPresent(User::invalidateTokens);
    }

    @Transactional(readOnly = true)
    public MeDto me(Long userId) {
        return userRepository.findById(userId)
                .map(MeDto::of)
                .orElseThrow(() -> ApiException.notFound("Benutzer nicht gefunden"));
    }
}

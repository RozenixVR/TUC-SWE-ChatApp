package de.gruppe05.messenger.security;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import de.gruppe05.messenger.user.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

/**
 * Erstellt und prüft JSON Web Tokens (JWT).
 *
 * Das Token enthält die Benutzer-ID und eine "Token-Version". Beim Logout wird die
 * Version des Benutzers erhöht – dadurch werden alle alten Tokens sofort ungültig.
 */
@Service
public class JwtService {

    private static final String VERSION_CLAIM = "ver";

    private final SecretKey key;
    private final Duration validity;

    public JwtService(@Value("${messenger.jwt.secret}") String secret,
                      @Value("${messenger.jwt.validity-hours}") long validityHours) {
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException("JWT_SECRET muss mindestens 32 Zeichen lang sein");
        }
        this.key = Keys.hmacShaKeyFor(bytes);
        this.validity = Duration.ofHours(validityHours);
    }

    public String createToken(User user) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(String.valueOf(user.getId()))
                .claim(VERSION_CLAIM, user.getTokenVersion())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(validity)))
                .signWith(key)
                .compact();
    }

    /** Liefert die Token-Daten oder leer, wenn das Token ungültig/abgelaufen ist. */
    public Optional<TokenData> parse(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            Long userId = Long.valueOf(claims.getSubject());
            Integer version = claims.get(VERSION_CLAIM, Integer.class);
            return Optional.of(new TokenData(userId, version == null ? -1 : version));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    public record TokenData(Long userId, int tokenVersion) {
    }
}

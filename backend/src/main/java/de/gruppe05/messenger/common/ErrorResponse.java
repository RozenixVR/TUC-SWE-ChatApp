package de.gruppe05.messenger.common;

import java.time.Instant;

/** Einheitliches Fehlerformat für alle API-Antworten. */
public record ErrorResponse(int status, String error, String message, Instant timestamp) {

    public static ErrorResponse of(int status, String error, String message) {
        return new ErrorResponse(status, error, message, Instant.now());
    }
}

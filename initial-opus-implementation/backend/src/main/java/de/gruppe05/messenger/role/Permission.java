package de.gruppe05.messenger.role;

/**
 * Einzelne Funktionen, die einer Rolle erlaubt werden können.
 * Welche Rolle welche Berechtigung hat, wird in der Datenbank gespeichert
 * und kann vom Schuladmin in der App angepasst werden (modular).
 *
 * Neue Funktion? -> Hier einen Wert ergaenzen und im Code per
 * {@code @PreAuthorize("hasAuthority('NEUER_WERT')")} oder im Service prüfen.
 */
public enum Permission {
    /** Benutzerkonten anlegen, bearbeiten, freischalten, sperren, Rollen zuweisen */
    USER_MANAGE,
    /** Rollen, Berechtigungen und Kommunikationsregeln verwalten */
    ROLE_MANAGE,
    /** Klassen und Eltern-Kind-Zuordnungen verwalten */
    CLASS_MANAGE,
    /** Direktnachrichten schreiben */
    DIRECT_MESSAGE,
    /** Gruppenchats erstellen */
    GROUP_CREATE,
    /** Nachrichtenkanäle erstellen (nur Admins des Kanals schreiben) */
    CHANNEL_CREATE
}

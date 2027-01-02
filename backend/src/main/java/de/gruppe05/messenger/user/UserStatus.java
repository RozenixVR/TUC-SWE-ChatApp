package de.gruppe05.messenger.user;

public enum UserStatus {
    /** Selbst registriert, wartet auf Freischaltung durch den Schuladmin */
    PENDING,
    /** Aktives Konto */
    ACTIVE,
    /** Vom Schuladmin gesperrt */
    DISABLED
}

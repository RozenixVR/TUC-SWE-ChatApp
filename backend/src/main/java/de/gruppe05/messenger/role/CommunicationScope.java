package de.gruppe05.messenger.role;

/**
 * Einschränkung einer Kommunikationsregel "Rolle A darf Rolle B anschreiben".
 */
public enum CommunicationScope {
    /** Alle Nutzer der Zielrolle */
    ANY,
    /** Nur Nutzer, die mit dem Absender in mindestens einer gemeinsamen Klasse sind */
    SAME_CLASS,
    /** Nur die eigenen Kinder (z.B. Eltern -> Schüler) */
    OWN_CHILDREN,
    /** Nur die eigenen Eltern (z.B. Schüler -> Eltern) */
    OWN_PARENTS,
    /** Eltern von Schülern aus den eigenen Klassen (z.B. Lehrkraft -> Eltern) */
    PARENTS_OF_CLASS,
    /** Lehrkräfte/Mitglieder der Klassen der eigenen Kinder (z.B. Eltern -> Lehrkraft) */
    TEACHERS_OF_CHILDREN
}

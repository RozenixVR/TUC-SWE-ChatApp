package de.gruppe05.messenger.chat;

public enum ConversationType {
    /** Direktnachricht zwischen genau zwei Personen */
    DIRECT,
    /** Gruppenchat – alle Mitglieder dürfen schreiben */
    GROUP,
    /** Nachrichtenkanal – nur Gruppenadmins dürfen schreiben, alle lesen */
    CHANNEL
}

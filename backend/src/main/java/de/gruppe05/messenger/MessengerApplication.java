package de.gruppe05.messenger;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

/**
 * Einstiegspunkt des Backends.
 *
 * Aufbau als modularer Monolith – jedes Paket ist ein Modul mit klarer Aufgabe:
 * <ul>
 *   <li>{@code auth}          – Registrierung, Login, Logout</li>
 *   <li>{@code security}      – JWT, Filter, Spring-Security-Konfiguration</li>
 *   <li>{@code user}          – Benutzerkonten (Verwaltung durch Schuladmin)</li>
 *   <li>{@code role}          – Rollen, Berechtigungen, Kommunikationsregeln</li>
 *   <li>{@code school}        – Klassen und Eltern-Kind-Zuordnungen</li>
 *   <li>{@code communication} – Prüft, wer wen anschreiben darf</li>
 *   <li>{@code chat}          – Unterhaltungen, Direktnachrichten, Nachrichten</li>
 *   <li>{@code group}         – Gruppenchats und Kanäle verwalten</li>
 *   <li>{@code common}        – Fehlerbehandlung, Startdaten</li>
 * </ul>
 */
// Standard-Testbenutzer von Spring Security abschalten – wir nutzen eigene Benutzer + JWT
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class MessengerApplication {

    public static void main(String[] args) {
        SpringApplication.run(MessengerApplication.class, args);
    }
}

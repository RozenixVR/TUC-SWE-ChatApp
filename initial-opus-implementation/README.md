# Schul-Messenger – Minimum Viable Product (Gruppe 05)

Ein Messenger für Schulen. Er besteht aus einer **Android-App** (React Native, Expo, TypeScript) und einem **Backend** (Java, Spring Boot, PostgreSQL). Das Backend läuft in Docker Compose.

---

## 1. Was ist enthalten? (Abgleich mit der MVP-Definition)

| MVP-Punkt | Umsetzung |
|---|---|
| **1. Benutzerverwaltung & Accounts** | Registrieren (Konto wartet auf Freischaltung), Login und Logout (JWT), Verwaltung der Konten durch den Schuladmin (anlegen, freischalten, sperren, Passwort zurücksetzen, Rolle zuweisen) |
| Rollenbasiertes Berechtigungssystem | Rollen *Schuladministration, Lehrkraft, Elternteil, Schüler/in*. Weitere Rollen kann der Admin in der App anlegen. Jede Rolle hat einzeln schaltbare Berechtigungen. |
| **2. Nachrichtentypen** | Nur Textnachrichten (`MessageType.TEXT`). Weitere Typen lassen sich später ergänzen. |
| **3. Direktnachrichten** | Senden, empfangen und lesen. Die Chats stehen im Home-Bereich mit Anzahl ungelesener Nachrichten und werden in PostgreSQL gespeichert. |
| Kommunikationsberechtigungen | Regeln der Form „Rolle A darf Rolle B anschreiben“ mit Einschränkung, z. B. *Eltern → nur eigene Kinder* oder *Lehrkraft → nur Schüler der eigenen Klassen*. Das Backend prüft sie. |
| **4. Gruppenverwaltung** | Gruppenchats und Nachrichtenkanäle (im Kanal schreiben nur Admins). Maximal 30 Mitglieder. Der Ersteller wird Admin, Admins können weitere Admins ernennen, und es bleibt immer mindestens ein Admin. Mitglieder lassen sich hinzufügen und entfernen, Gruppen umbenennen, verlassen und löschen. |
| **5. Verschlüsselung** | HTTPS über einen Caddy-Reverse-Proxy (optionales Docker-Profil). Passwörter werden als BCrypt-Hash gespeichert, das Token liegt im verschlüsselten SecureStore des Geräts. Ende-zu-Ende-Verschlüsselung ist zurückgestellt. |
| **Nicht im MVP** | Sprachnachrichten, Umfragen, PDFs, Wortfilter, Meldefunktion, Darkmode und ähnliche Zusatzfunktionen |

---

## 2. Architektur

```mermaid
flowchart LR
    subgraph Handy["📱 Android-App (React Native + Expo, TypeScript)"]
        UI["Screens<br/>(Login, Chats, Gruppen, Verwaltung)"] --> API["src/api<br/>fetch + JWT-Token"]
    end
    API -- "REST / JSON<br/>(Entwicklung: http://…:8080)" --> BE
    API -. "Produktion: HTTPS" .-> CADDY["Caddy<br/>(HTTPS-Proxy, optional)"]
    CADDY --> BE
    subgraph Docker["🐳 Docker Compose"]
        BE["Spring Boot Backend (Java 21)<br/>modularer Monolith"] -- "JPA / Hibernate" --> DB[("PostgreSQL")]
    end
```

Die App holt neue Nachrichten im MVP alle 3 Sekunden per **Polling**. Echtzeit über WebSockets ist eine spätere Erweiterung.

---

## 3. Projektstruktur – wo welche Datei hingehört

```
schul-messenger/
├── docker-compose.yml          ← startet PostgreSQL + Backend (+ optional Caddy)
├── .env.example                ← Vorlage für Passwörter/Secrets → nach .env kopieren
├── caddy/Caddyfile             ← HTTPS-Reverse-Proxy
│
├── backend/                    ← Java + Spring Boot (Maven-Projekt)
│   ├── pom.xml                 ← Abhängigkeiten (Spring Web, JPA, Security, PostgreSQL, JWT)
│   ├── Dockerfile              ← baut das Backend im Container
│   ├── api-test.http           ← Beispiel-Anfragen zum Testen ohne App
│   └── src/main/
│       ├── resources/application.yml   ← Konfiguration (DB, JWT, Gruppengröße …)
│       └── java/de/gruppe05/messenger/
│           ├── MessengerApplication.java   ← Startklasse
│           ├── auth/           ← Registrieren, Login, Logout, /me
│           ├── security/       ← JWT erzeugen/prüfen, Filter, Spring-Security-Konfiguration
│           ├── user/           ← Benutzer-Entity + Benutzerverwaltung (Admin)
│           ├── role/           ← Rollen, Berechtigungen, Kommunikationsregeln
│           ├── school/         ← Klassen + Eltern-Kind-Zuordnung
│           ├── communication/  ← CommunicationPolicy: „Darf A an B schreiben?“ + Kontaktliste
│           ├── chat/           ← Unterhaltungen, Nachrichten, Direktchats, Lesestatus
│           ├── group/          ← Gruppen/Kanäle verwalten
│           └── common/         ← Fehlerbehandlung, Health-Check, Startdaten (DataInitializer)
│
└── frontend/                   ← React Native + Expo (TypeScript), nur Android
    ├── package.json            ← Abhängigkeiten (Expo SDK 58, React Navigation, SecureStore)
    ├── app.json                ← App-Name, Android-Paketname
    ├── .env.example            ← Adresse des Backends → nach .env kopieren
    ├── App.tsx                 ← Einstieg: AuthProvider + Navigation
    └── src/
        ├── config.ts           ← API-URL, Polling-Intervalle
        ├── api/                ← HTTP-Client, alle Endpunkte, TypeScript-Typen
        ├── auth/AuthContext.tsx← Login-Zustand, Token im SecureStore
        ├── navigation/         ← Stack + Tabs (Chats | Gruppen | Verwaltung | Profil)
        ├── components/         ← Buttons, Eingabefelder, Listen, Kontaktauswahl
        ├── hooks/              ← Polling, solange ein Screen sichtbar ist
        └── screens/
            ├── LoginScreen / RegisterScreen        ← Login- und Registrierungsoberfläche
            ├── HomeScreen                          ← Chatliste (Home-Bereich)
            ├── NewChatScreen / ChatScreen          ← Direktnachrichten, Nachrichtenansicht mit Senden
            ├── GroupsScreen                        ← Gruppenübersicht
            ├── CreateGroupScreen / GroupManageScreen / AddMembersScreen ← Gruppenverwaltung
            ├── ProfileScreen                       ← Profil + Abmelden
            └── admin/                              ← Benutzerübersicht, Benutzer bearbeiten,
                                                      Rollen & Rechte, Klassen
```

---

## 4. Benötigte Programme

| Programm | Wofür | Wer braucht es |
|---|---|---|
| **Git** | Code gemeinsam verwalten | alle |
| **Docker Desktop** (inkl. Docker Compose) | PostgreSQL + Backend mit einem Befehl starten | alle |
| **Node.js LTS** (22.13+ oder 24.3+) | Expo/React Native (`npm`, `npx`) | alle, die an der App arbeiten |
| **Android Studio** | Android-Emulator + Android SDK | alle, die die App testen (oder Handy mit **Expo Go**) |
| **Expo Go** (Play Store) | App auf dem echten Handy testen, ohne Build | optional |
| **IntelliJ IDEA** (Community reicht) + **JDK 21** | Backend entwickeln und debuggen (bringt Maven mit) | Backend-Team |
| **VS Code** | Frontend-Code bearbeiten | optional |
| DBeaver / pgAdmin | In die Datenbank schauen | optional |

Einen Mac braucht ihr nicht: Das MVP läuft nur auf Android.

---

## 5. Schnellstart – Schritt für Schritt

### Schritt 1: Projekt holen
ZIP entpacken (oder Repository klonen) und im Terminal in den Ordner `schul-messenger` wechseln.

### Schritt 2: Secrets anlegen
```bash
cp .env.example .env
```
Öffne `.env` und ändere mindestens `DB_PASSWORD`, `JWT_SECRET` und `ADMIN_PASSWORD`.
Ein sicheres JWT-Secret erzeugst du z. B. mit `openssl rand -base64 48`.
Mit `DEMO_DATA=true` werden Testkonten angelegt (siehe Schritt 6).

### Schritt 3: Backend + Datenbank starten
```bash
docker compose up --build
```
Der erste Start dauert einige Minuten, weil Maven alle Abhängigkeiten lädt.
Test im Browser: <http://localhost:8080/api/health> sollte `{"status":"ok"}` zeigen.

### Schritt 4: App installieren und konfigurieren
```bash
cd frontend
npm install
cp .env.example .env
```
In `frontend/.env` steht die Adresse des Backends:
- **Android-Emulator:** `EXPO_PUBLIC_API_URL=http://10.0.2.2:8080` (`10.0.2.2` ist im Emulator die Adresse deines PCs)
- **Echtes Handy im selben WLAN:** `EXPO_PUBLIC_API_URL=http://<IP-deines-PCs>:8080` (IP mit `ipconfig` bzw. `ip a` herausfinden)

### Schritt 5: App starten
1. Android Studio öffnen und im **Device Manager** einen Emulator starten (z. B. Pixel, aktuelles Android).
2. Im Ordner `frontend`:
   ```bash
   npx expo start
   ```
3. Im Terminal **`a`** drücken. Die App öffnet sich im Emulator, Expo Go wird dabei automatisch installiert.
   Auf dem echten Handy scannst du stattdessen den QR-Code mit der App **Expo Go**.

### Schritt 6: Ausprobieren
| Benutzer | Passwort | Rolle |
|---|---|---|
| `admin` | aus `.env` (`ADMIN_PASSWORD`) | Schuladministration |
| `lehrer` | `Passwort123` | Lehrkraft, Klasse 5a *(nur mit DEMO_DATA=true)* |
| `schueler` | `Passwort123` | Schüler/in, Klasse 5a, Kind von `eltern` |
| `schueler2` | `Passwort123` | Schüler/in, Klasse 5a |
| `eltern` | `Passwort123` | Elternteil von `schueler` |

Testideen:
- Als `lehrer` einen neuen Chat starten: Du siehst nur Personen, die du laut Regeln anschreiben darfst.
- Als `eltern` siehst du nur dein Kind, dessen Lehrkräfte und die Schuladministration.
- Als `lehrer` eine Gruppe oder einen Kanal erstellen und Mitglieder verwalten.
- In der App ein neues Konto registrieren und es als `admin` unter **Verwaltung → Benutzer** freischalten.
- Unter **Verwaltung → Rollen & Rechte** Berechtigungen ein- und ausschalten und Kommunikationsregeln ändern.

---

## 6. Entwickeln ohne Docker-Backend (IntelliJ)

1. Nur die Datenbank starten: `docker compose up db`
2. In IntelliJ **File → Open → `backend/pom.xml`** (als Projekt öffnen), JDK 21 auswählen.
3. `MessengerApplication` starten. Die Standardwerte in `application.yml` passen zur lokalen DB, sofern `DB_PASSWORD` in `.env` den Wert `messenger` hat. Sonst in der Run-Configuration die Umgebungsvariable `DB_PASSWORD=…` setzen (Testdaten zusätzlich mit `DEMO_DATA=true`).
4. Mit `backend/api-test.http` kannst du die API direkt aus IntelliJ testen.

Alternativ im Terminal mit installiertem Maven: `cd backend && mvn spring-boot:run`.

---

## 7. REST-API (Überblick)

Alle Endpunkte außer Registrieren, Login und Health brauchen den Header `Authorization: Bearer <token>`.

| Methode | Pfad | Zweck | Recht |
|---|---|---|---|
| POST | `/api/auth/register` | Registrieren (Status PENDING) | – |
| POST | `/api/auth/login` | Login → Token | – |
| POST | `/api/auth/logout` | Abmelden (Token ungültig) | eingeloggt |
| GET | `/api/auth/me` | Eigenes Profil + Berechtigungen | eingeloggt |
| GET | `/api/contacts` | Wen darf ich anschreiben? | eingeloggt |
| GET | `/api/conversations` | Chatliste (Home) | eingeloggt |
| POST | `/api/conversations/direct` | Direktchat öffnen/anlegen | DIRECT_MESSAGE |
| GET | `/api/conversations/{id}` | Details + Mitglieder | Mitglied |
| GET | `/api/conversations/{id}/messages?after=&before=&limit=` | Nachrichten laden | Mitglied |
| POST | `/api/conversations/{id}/messages` | Nachricht senden | Mitglied (+ Regeln) |
| POST | `/api/conversations/{id}/read` | Als gelesen markieren | Mitglied |
| POST | `/api/groups` | Gruppe/Kanal erstellen | GROUP_CREATE / CHANNEL_CREATE |
| PUT / DELETE | `/api/groups/{id}` | Umbenennen / löschen | Gruppenadmin |
| POST | `/api/groups/{id}/members` | Mitglieder hinzufügen | Gruppenadmin |
| DELETE | `/api/groups/{id}/members/{userId}` | Entfernen bzw. verlassen | Gruppenadmin / selbst |
| PUT | `/api/groups/{id}/members/{userId}/admin` | Admin-Rechte setzen | Gruppenadmin |
| GET/POST/PUT | `/api/users…` | Benutzerverwaltung | USER_MANAGE |
| GET/POST/PUT/DELETE | `/api/roles…` | Rollen + Berechtigungen | ROLE_MANAGE |
| GET/PUT/DELETE | `/api/communication-rules…` | Wer darf wen anschreiben | ROLE_MANAGE |
| GET/POST/PUT/DELETE | `/api/school/…` | Klassen, Eltern-Kind-Zuordnung | CLASS_MANAGE |

---

## 8. Standard-Rollen und Kommunikationsregeln

Diese Werte werden beim ersten Start angelegt (`common/DataInitializer.java`) und lassen sich danach in der App ändern.

| Rolle | Berechtigungen | darf direkt anschreiben |
|---|---|---|
| Schuladministration | alle | alle |
| Lehrkraft | Direktnachrichten, Gruppen, Kanäle | Admins, Lehrkräfte, **Schüler der eigenen Klassen**, **Eltern dieser Schüler** |
| Elternteil | Direktnachrichten | Admins, **eigene Kinder**, **Lehrkräfte der eigenen Kinder** |
| Schüler/in | Direktnachrichten | **eigene Eltern**, **Lehrkräfte und Mitschüler der eigenen Klassen** |

Wenn A an B schreiben darf, kann B in diesem Chat auch antworten.
Damit die Regeln greifen, muss der Admin **Klassen** anlegen und den Benutzern zuordnen (**Verwaltung → Benutzer → Klassen / Kinder**).

---

## 9. Sicherheit & HTTPS

- Passwörter werden nur als BCrypt-Hash gespeichert.
- Login-Token (JWT) sind 24 h gültig. Logout, Sperren und Passwort-Reset machen alle bestehenden Tokens sofort ungültig.
- Alle Rechte und Kommunikationsregeln prüft **das Backend**. Die App blendet Funktionen nur zusätzlich aus.
- **HTTPS:** Auf einem Server mit Domain in `.env` `DOMAIN=chat.eure-schule.de` setzen und mit
  `docker compose --profile https up -d --build` starten. Caddy holt automatisch ein Let's-Encrypt-Zertifikat.
  In der App dann `EXPO_PUBLIC_API_URL=https://chat.eure-schule.de` eintragen.
  Fertig gebaute Android-Apps (Release) erlauben ohnehin kein unverschlüsseltes HTTP.

---

## 10. Häufige Probleme

| Problem | Lösung |
|---|---|
| App zeigt „Server nicht erreichbar“ | URL in `frontend/.env` prüfen (Emulator: `10.0.2.2`, Handy: IP des PCs), dann `npx expo start -c`. Läuft das Backend? Blockiert die Firewall Port 8080? |
| `.env`-Änderung wirkt nicht | Expo mit `npx expo start -c` neu starten (Cache leeren) |
| Port 5432 oder 8080 belegt | Lokales PostgreSQL bzw. anderes Programm beenden oder Port in `docker-compose.yml` ändern |
| Nach Änderung an Entities/Enums Fehler in der DB | Entwicklungs-DB zurücksetzen: `docker compose down -v` (**löscht alle Daten!**) |
| Expo Go meldet eine falsche SDK-Version | Expo Go aktualisieren. Expo Go unterstützt immer nur die aktuelle SDK-Version. |
| `npm install` meldet Versionskonflikte | `npx expo install --fix` |

---

## 11. Nächste Schritte nach dem MVP

- **Echtzeit:** WebSockets (Spring WebSocket/STOMP) statt Polling, Push-Benachrichtigungen (Expo Notifications)
- **Datenbank-Migrationen** mit Flyway statt `ddl-auto: update`
- **Ende-zu-Ende-Verschlüsselung** der Nachrichten
- Weitere Nachrichtentypen: Sprachnachrichten, Dateien/PDFs, Umfragen
- Informationsgruppen, Wortfilter, Meldefunktion, Einladungen mit Annahme/Ablehnung
- Automatische Tests (JUnit/Testcontainers im Backend, Jest im Frontend)
- Einstellungen wie Schriftgröße und Darkmode

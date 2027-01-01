/**
 * Adresse des Backends.
 * Wird ueber die Datei .env im Ordner frontend gesetzt (Vorlage: .env.example):
 *   EXPO_PUBLIC_API_URL=http://10.0.2.2:8080        -> Android-Emulator (10.0.2.2 = PC)
 *   EXPO_PUBLIC_API_URL=http://192.168.178.20:8080  -> echtes Handy im gleichen WLAN (IP des PCs)
 *   EXPO_PUBLIC_API_URL=https://chat.meine-schule.de -> Server mit HTTPS (Caddy)
 */
export const API_URL = (process.env.EXPO_PUBLIC_API_URL ?? 'http://10.0.2.2:8080').replace(/\/+$/, '');

/** Wie oft neue Nachrichten abgefragt werden (MVP: Polling statt WebSocket). */
export const POLL_INTERVAL_CHAT_MS = 3000;
export const POLL_INTERVAL_LIST_MS = 5000;

/** Anzahl Nachrichten pro Seite beim Laden eines Chats. */
export const MESSAGE_PAGE_SIZE = 50;

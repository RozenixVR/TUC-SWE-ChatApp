import type { CommunicationScope, Permission, UserStatus } from '../api/types';

export function fullName(person: { firstName: string; lastName: string }): string {
  return `${person.firstName} ${person.lastName}`.trim();
}

export function initials(name: string): string {
  const parts = name.trim().split(/\s+/).filter(Boolean);
  const letters = parts.length >= 2 ? parts[0][0] + parts[parts.length - 1][0] : (parts[0] ?? '?').slice(0, 2);
  return letters.toUpperCase();
}

function pad(value: number): string {
  return value < 10 ? `0${value}` : String(value);
}

/** Heute: "14:05", sonst "12.03." bzw. "12.03.25" */
export function formatTime(iso: string): string {
  const date = new Date(iso);
  const now = new Date();
  const time = `${pad(date.getHours())}:${pad(date.getMinutes())}`;
  if (date.toDateString() === now.toDateString()) {
    return time;
  }
  const day = `${pad(date.getDate())}.${pad(date.getMonth() + 1)}.`;
  return date.getFullYear() === now.getFullYear() ? day : `${day}${String(date.getFullYear()).slice(2)}`;
}

export function formatClock(iso: string): string {
  const date = new Date(iso);
  return `${pad(date.getHours())}:${pad(date.getMinutes())}`;
}

export const PERMISSION_LABELS: Record<Permission, string> = {
  USER_MANAGE: 'Benutzer verwalten',
  ROLE_MANAGE: 'Rollen & Rechte verwalten',
  CLASS_MANAGE: 'Klassen & Eltern-Kind verwalten',
  DIRECT_MESSAGE: 'Direktnachrichten schreiben',
  GROUP_CREATE: 'Gruppen erstellen',
  CHANNEL_CREATE: 'Kanäle erstellen',
};

export const ALL_PERMISSIONS = Object.keys(PERMISSION_LABELS) as Permission[];

export const SCOPE_LABELS: Record<CommunicationScope, string> = {
  ANY: 'alle',
  SAME_CLASS: 'nur gleiche Klasse',
  OWN_CHILDREN: 'nur eigene Kinder',
  OWN_PARENTS: 'nur eigene Eltern',
  PARENTS_OF_CLASS: 'Eltern der eigenen Klassen',
  TEACHERS_OF_CHILDREN: 'Lehrkräfte der eigenen Kinder',
};

export const ALL_SCOPES = Object.keys(SCOPE_LABELS) as CommunicationScope[];

export const STATUS_LABELS: Record<UserStatus, string> = {
  PENDING: 'Wartet auf Freischaltung',
  ACTIVE: 'Aktiv',
  DISABLED: 'Gesperrt',
};

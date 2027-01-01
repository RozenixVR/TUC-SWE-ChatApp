import { query, request } from './client';
import type {
  CommunicationRule,
  CommunicationScope,
  ConversationDetail,
  ConversationSummary,
  ConversationType,
  CreateUserData,
  LoginResponse,
  Me,
  Message,
  Permission,
  RegisterData,
  Role,
  SchoolClass,
  UpdateUserData,
  User,
  UserStatus,
  UserSummary,
} from './types';

/** Alle Aufrufe der Backend-API an einer Stelle. */

export const authApi = {
  login: (username: string, password: string) =>
    request<LoginResponse>('POST', '/api/auth/login', { username, password }),
  register: (data: RegisterData) => request<{ message: string }>('POST', '/api/auth/register', data),
  logout: () => request<void>('POST', '/api/auth/logout'),
  me: () => request<Me>('GET', '/api/auth/me'),
};

export const contactsApi = {
  /** Personen, die ich laut Kommunikationsregeln anschreiben darf */
  list: () => request<UserSummary[]>('GET', '/api/contacts'),
};

export const chatApi = {
  list: () => request<ConversationSummary[]>('GET', '/api/conversations'),
  openDirect: (userId: number) =>
    request<ConversationSummary>('POST', '/api/conversations/direct', { userId }),
  get: (id: number) => request<ConversationDetail>('GET', `/api/conversations/${id}`),
  messages: (id: number, params: { after?: number; before?: number; limit?: number } = {}) =>
    request<Message[]>('GET', `/api/conversations/${id}/messages${query(params)}`),
  send: (id: number, content: string) =>
    request<Message>('POST', `/api/conversations/${id}/messages`, { content }),
  markRead: (id: number, messageId: number) =>
    request<void>('POST', `/api/conversations/${id}/read`, { messageId }),
};

export const groupApi = {
  create: (name: string, type: ConversationType, memberIds: number[]) =>
    request<ConversationDetail>('POST', '/api/groups', { name, type, memberIds }),
  rename: (id: number, name: string) => request<ConversationDetail>('PUT', `/api/groups/${id}`, { name }),
  remove: (id: number) => request<void>('DELETE', `/api/groups/${id}`),
  addMembers: (id: number, userIds: number[]) =>
    request<ConversationDetail>('POST', `/api/groups/${id}/members`, { userIds }),
  /** Gibt undefined zurueck, wenn man selbst ausgetreten ist bzw. die Gruppe geloescht wurde */
  removeMember: (id: number, userId: number) =>
    request<ConversationDetail | undefined>('DELETE', `/api/groups/${id}/members/${userId}`),
  setAdmin: (id: number, userId: number, admin: boolean) =>
    request<ConversationDetail>('PUT', `/api/groups/${id}/members/${userId}/admin`, { admin }),
};

export const userApi = {
  list: (status?: UserStatus) => request<User[]>('GET', `/api/users${query({ status })}`),
  get: (id: number) => request<User>('GET', `/api/users/${id}`),
  create: (data: CreateUserData) => request<User>('POST', '/api/users', data),
  update: (id: number, data: UpdateUserData) => request<User>('PUT', `/api/users/${id}`, data),
  setPassword: (id: number, password: string) =>
    request<void>('PUT', `/api/users/${id}/password`, { password }),
};

export const roleApi = {
  list: () => request<Role[]>('GET', '/api/roles'),
  create: (name: string, displayName: string, permissions: Permission[]) =>
    request<Role>('POST', '/api/roles', { name, displayName, permissions }),
  update: (id: number, displayName: string, permissions: Permission[]) =>
    request<Role>('PUT', `/api/roles/${id}`, { displayName, permissions }),
  remove: (id: number) => request<void>('DELETE', `/api/roles/${id}`),
  rules: () => request<CommunicationRule[]>('GET', '/api/communication-rules'),
  saveRule: (fromRoleId: number, toRoleId: number, scope: CommunicationScope) =>
    request<CommunicationRule>('PUT', '/api/communication-rules', { fromRoleId, toRoleId, scope }),
  deleteRule: (id: number) => request<void>('DELETE', `/api/communication-rules/${id}`),
};

export const schoolApi = {
  classes: () => request<SchoolClass[]>('GET', '/api/school/classes'),
  createClass: (name: string) => request<SchoolClass>('POST', '/api/school/classes', { name }),
  deleteClass: (id: number) => request<void>('DELETE', `/api/school/classes/${id}`),
  setUserClasses: (userId: number, classIds: number[]) =>
    request<User>('PUT', `/api/school/users/${userId}/classes`, { ids: classIds }),
  setChildren: (parentId: number, childIds: number[]) =>
    request<User>('PUT', `/api/school/users/${parentId}/children`, { ids: childIds }),
};

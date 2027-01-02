// TypeScript-Typen passend zu den DTOs des Spring-Boot-Backends.

export type Permission =
  | 'USER_MANAGE'
  | 'ROLE_MANAGE'
  | 'CLASS_MANAGE'
  | 'DIRECT_MESSAGE'
  | 'GROUP_CREATE'
  | 'CHANNEL_CREATE';

export type CommunicationScope =
  | 'ANY'
  | 'SAME_CLASS'
  | 'OWN_CHILDREN'
  | 'OWN_PARENTS'
  | 'PARENTS_OF_CLASS'
  | 'TEACHERS_OF_CHILDREN';

export type UserStatus = 'PENDING' | 'ACTIVE' | 'DISABLED';
export type ConversationType = 'DIRECT' | 'GROUP' | 'CHANNEL';
export type MessageType = 'TEXT';

export interface Me {
  id: number;
  username: string;
  firstName: string;
  lastName: string;
  roleName: string | null;
  roleDisplayName: string | null;
  permissions: Permission[];
}

export interface LoginResponse {
  token: string;
  user: Me;
}

export interface RegisterData {
  username: string;
  password: string;
  firstName: string;
  lastName: string;
}

export interface UserSummary {
  id: number;
  firstName: string;
  lastName: string;
  roleDisplayName: string | null;
}

export interface User {
  id: number;
  username: string;
  firstName: string;
  lastName: string;
  status: UserStatus;
  roleId: number | null;
  roleName: string | null;
  roleDisplayName: string | null;
  classIds: number[];
  childIds: number[];
  parentIds: number[];
  createdAt: string;
}

export interface CreateUserData {
  username: string;
  password: string;
  firstName: string;
  lastName: string;
  roleId: number;
}

export interface UpdateUserData {
  firstName: string;
  lastName: string;
  roleId: number | null;
  status: UserStatus;
}

export interface Role {
  id: number;
  name: string;
  displayName: string;
  permissions: Permission[];
  userCount: number;
}

export interface CommunicationRule {
  id: number;
  fromRoleId: number;
  fromRoleName: string;
  toRoleId: number;
  toRoleName: string;
  scope: CommunicationScope;
}

export interface SchoolClass {
  id: number;
  name: string;
  members: UserSummary[];
}

export interface Message {
  id: number;
  conversationId: number;
  senderId: number | null;
  senderName: string;
  type: MessageType;
  content: string;
  sentAt: string;
}

export interface ConversationSummary {
  id: number;
  type: ConversationType;
  title: string;
  lastMessage: Message | null;
  unreadCount: number;
  memberCount: number;
  lastActivityAt: string;
}

export interface Member {
  userId: number;
  firstName: string;
  lastName: string;
  roleDisplayName: string | null;
  admin: boolean;
}

export interface ConversationDetail {
  id: number;
  type: ConversationType;
  title: string;
  name: string | null;
  members: Member[];
  currentUserIsAdmin: boolean;
  canWrite: boolean;
  maxMembers: number;
}

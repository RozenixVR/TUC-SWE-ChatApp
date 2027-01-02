import type { NavigatorScreenParams } from '@react-navigation/native';
import type { NativeStackNavigationProp, NativeStackScreenProps } from '@react-navigation/native-stack';

/** Tabs unten im Hauptbereich */
export type MainTabParamList = {
  Chats: undefined;
  Groups: undefined;
  Admin: undefined;
  Profile: undefined;
};

/** Alle Bildschirme des Root-Stacks (Login-Bereich + App-Bereich) */
export type RootStackParamList = {
  // nicht eingeloggt
  Login: undefined;
  Register: undefined;
  // eingeloggt
  Tabs: NavigatorScreenParams<MainTabParamList>;
  Chat: { conversationId: number; title: string };
  NewChat: undefined;
  CreateGroup: undefined;
  GroupManage: { conversationId: number };
  AddMembers: { conversationId: number; memberIds: number[] };
  UserList: undefined;
  UserEdit: { userId?: number };
  Roles: undefined;
  Classes: undefined;
};

export type RootNavigation = NativeStackNavigationProp<RootStackParamList>;
export type RootScreenProps<T extends keyof RootStackParamList> = NativeStackScreenProps<RootStackParamList, T>;

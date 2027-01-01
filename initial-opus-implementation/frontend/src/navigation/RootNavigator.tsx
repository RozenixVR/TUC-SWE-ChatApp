import { Ionicons } from '@expo/vector-icons';
import { createBottomTabNavigator } from '@react-navigation/bottom-tabs';
import { createNativeStackNavigator } from '@react-navigation/native-stack';
import type { ComponentProps } from 'react';

import { useAuth } from '../auth/AuthContext';
import { Loading } from '../components/ui';
import AddMembersScreen from '../screens/AddMembersScreen';
import AdminScreen from '../screens/admin/AdminScreen';
import ClassesScreen from '../screens/admin/ClassesScreen';
import RolesScreen from '../screens/admin/RolesScreen';
import UserEditScreen from '../screens/admin/UserEditScreen';
import UserListScreen from '../screens/admin/UserListScreen';
import ChatScreen from '../screens/ChatScreen';
import CreateGroupScreen from '../screens/CreateGroupScreen';
import GroupManageScreen from '../screens/GroupManageScreen';
import GroupsScreen from '../screens/GroupsScreen';
import HomeScreen from '../screens/HomeScreen';
import LoginScreen from '../screens/LoginScreen';
import NewChatScreen from '../screens/NewChatScreen';
import ProfileScreen from '../screens/ProfileScreen';
import RegisterScreen from '../screens/RegisterScreen';
import { colors } from '../theme';
import type { MainTabParamList, RootStackParamList } from './types';

const Stack = createNativeStackNavigator<RootStackParamList>();
const Tab = createBottomTabNavigator<MainTabParamList>();

type IconName = ComponentProps<typeof Ionicons>['name'];

function tabIcon(name: IconName) {
  return ({ color, size }: { color: string; size: number }) => <Ionicons name={name} color={color} size={size} />;
}

function MainTabs() {
  const { can } = useAuth();
  const isAdmin = can('USER_MANAGE') || can('ROLE_MANAGE') || can('CLASS_MANAGE');

  return (
    <Tab.Navigator screenOptions={{ tabBarActiveTintColor: colors.primary, headerTitleAlign: 'left' }}>
      <Tab.Screen
        name="Chats"
        component={HomeScreen}
        options={{ title: 'Chats', tabBarIcon: tabIcon('chatbubbles-outline') }}
      />
      <Tab.Screen
        name="Groups"
        component={GroupsScreen}
        options={{ title: 'Gruppen', tabBarIcon: tabIcon('people-outline') }}
      />
      {isAdmin && (
        <Tab.Screen
          name="Admin"
          component={AdminScreen}
          options={{ title: 'Verwaltung', tabBarIcon: tabIcon('settings-outline') }}
        />
      )}
      <Tab.Screen
        name="Profile"
        component={ProfileScreen}
        options={{ title: 'Profil', tabBarIcon: tabIcon('person-circle-outline') }}
      />
    </Tab.Navigator>
  );
}

/**
 * Nicht eingeloggt -> Login/Registrierung. Eingeloggt -> Tabs + Detailseiten.
 * (Auth-Flow nach React-Navigation-Muster: Screens werden je nach Login-Status definiert.)
 */
export default function RootNavigator() {
  const { user, initializing } = useAuth();

  if (initializing) {
    return <Loading />;
  }

  return (
    <Stack.Navigator screenOptions={{ headerBackTitle: 'Zurück' }}>
      {user ? (
        <>
          <Stack.Screen name="Tabs" component={MainTabs} options={{ headerShown: false }} />
          <Stack.Screen name="Chat" component={ChatScreen} options={({ route }) => ({ title: route.params.title })} />
          <Stack.Screen name="NewChat" component={NewChatScreen} options={{ title: 'Neuer Chat' }} />
          <Stack.Screen name="CreateGroup" component={CreateGroupScreen} options={{ title: 'Neue Gruppe' }} />
          <Stack.Screen name="GroupManage" component={GroupManageScreen} options={{ title: 'Gruppeninfo' }} />
          <Stack.Screen name="AddMembers" component={AddMembersScreen} options={{ title: 'Mitglieder hinzufügen' }} />
          <Stack.Screen name="UserList" component={UserListScreen} options={{ title: 'Benutzer' }} />
          <Stack.Screen name="UserEdit" component={UserEditScreen} options={{ title: 'Benutzer' }} />
          <Stack.Screen name="Roles" component={RolesScreen} options={{ title: 'Rollen & Rechte' }} />
          <Stack.Screen name="Classes" component={ClassesScreen} options={{ title: 'Klassen' }} />
        </>
      ) : (
        <>
          <Stack.Screen name="Login" component={LoginScreen} options={{ headerShown: false }} />
          <Stack.Screen name="Register" component={RegisterScreen} options={{ title: 'Registrieren' }} />
        </>
      )}
    </Stack.Navigator>
  );
}

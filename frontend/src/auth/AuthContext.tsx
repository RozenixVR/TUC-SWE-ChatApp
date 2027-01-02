import * as SecureStore from 'expo-secure-store';
import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react';

import { authApi } from '../api';
import { ApiError, setAuthToken, setUnauthorizedHandler } from '../api/client';
import type { Me, Permission } from '../api/types';

const TOKEN_KEY = 'auth_token';

interface AuthContextValue {
  user: Me | null;
  initializing: boolean;
  login: (username: string, password: string) => Promise<void>;
  logout: () => Promise<void>;
  refreshMe: () => Promise<void>;
  /** Hat der eingeloggte Benutzer diese Berechtigung? (steuert, welche Buttons/Tabs sichtbar sind) */
  can: (permission: Permission) => boolean;
}

const AuthContext = createContext<AuthContextValue | null>(null);

/**
 * Haelt den Login-Zustand. Das Token wird verschluesselt im SecureStore des Geraets gespeichert,
 * damit man nach einem Neustart der App angemeldet bleibt.
 */
export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<Me | null>(null);
  const [initializing, setInitializing] = useState(true);

  const clearSession = useCallback(async () => {
    setAuthToken(null);
    setUser(null);
    await SecureStore.deleteItemAsync(TOKEN_KEY);
  }, []);

  useEffect(() => {
    setUnauthorizedHandler(() => {
      void clearSession();
    });

    (async () => {
      try {
        const token = await SecureStore.getItemAsync(TOKEN_KEY);
        if (token) {
          setAuthToken(token);
          setUser(await authApi.me());
        }
      } catch (error) {
        if (error instanceof ApiError && (error.status === 401 || error.status === 403)) {
          await clearSession();
        }
      } finally {
        setInitializing(false);
      }
    })();

    return () => setUnauthorizedHandler(null);
  }, [clearSession]);

  const login = useCallback(async (username: string, password: string) => {
    const response = await authApi.login(username, password);
    setAuthToken(response.token);
    await SecureStore.setItemAsync(TOKEN_KEY, response.token);
    setUser(response.user);
  }, []);

  const logout = useCallback(async () => {
    try {
      await authApi.logout(); // Token wird serverseitig ungueltig
    } catch {
      // auch ohne Server lokal abmelden
    } finally {
      await clearSession();
    }
  }, [clearSession]);

  const refreshMe = useCallback(async () => {
    setUser(await authApi.me());
  }, []);

  const value = useMemo<AuthContextValue>(
    () => ({
      user,
      initializing,
      login,
      logout,
      refreshMe,
      can: (permission) => user?.permissions.includes(permission) ?? false,
    }),
    [user, initializing, login, logout, refreshMe],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthContextValue {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth muss innerhalb von <AuthProvider> verwendet werden');
  }
  return context;
}

import { useHeaderHeight } from '@react-navigation/elements';
import { useEffect, useMemo, useState } from 'react';
import { KeyboardAvoidingView, ScrollView, StyleSheet, Text } from 'react-native';

import { roleApi, schoolApi, userApi } from '../../api';
import { errorMessage } from '../../api/client';
import type { Role, SchoolClass, User, UserStatus } from '../../api/types';
import { useAuth } from '../../auth/AuthContext';
import { Button, Card, Chip, ChipGroup, ErrorText, Loading, SectionTitle, TextField } from '../../components/ui';
import type { RootScreenProps } from '../../navigation/types';
import { colors, spacing } from '../../theme';
import { STATUS_LABELS, fullName } from '../../utils/format';

const STATUSES: UserStatus[] = ['PENDING', 'ACTIVE', 'DISABLED'];

function sameIds(a: number[], b: number[]): boolean {
  return a.length === b.length && [...a].sort().join(',') === [...b].sort().join(',');
}

/**
 * Benutzer anlegen (ohne userId) oder bearbeiten:
 * Name, Rolle, Status (Freischalten/Sperren), Passwort, Klassen und Kinder (Eltern-Kind).
 */
export default function UserEditScreen({ route, navigation }: RootScreenProps<'UserEdit'>) {
  const userId = route.params?.userId;
  const isNew = userId === undefined;
  const { can, user: me, refreshMe } = useAuth();
  const canClasses = can('CLASS_MANAGE');
  const headerHeight = useHeaderHeight();

  const [roles, setRoles] = useState<Role[]>([]);
  const [classes, setClasses] = useState<SchoolClass[]>([]);
  const [allUsers, setAllUsers] = useState<User[]>([]);
  const [original, setOriginal] = useState<User | null>(null);

  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [firstName, setFirstName] = useState('');
  const [lastName, setLastName] = useState('');
  const [roleId, setRoleId] = useState<number | null>(null);
  const [status, setStatus] = useState<UserStatus>('ACTIVE');
  const [classIds, setClassIds] = useState<number[]>([]);
  const [childIds, setChildIds] = useState<number[]>([]);
  const [childSearch, setChildSearch] = useState('');

  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    navigation.setOptions({ title: isNew ? 'Neuer Benutzer' : 'Benutzer bearbeiten' });
    (async () => {
      try {
        const [roleList, classList, users] = await Promise.all([
          roleApi.list(),
          canClasses ? schoolApi.classes() : Promise.resolve<SchoolClass[]>([]),
          canClasses && !isNew ? userApi.list() : Promise.resolve<User[]>([]),
        ]);
        setRoles(roleList);
        setClasses(classList);
        setAllUsers(users);
        if (!isNew) {
          const u = await userApi.get(userId);
          setOriginal(u);
          setFirstName(u.firstName);
          setLastName(u.lastName);
          setRoleId(u.roleId);
          setStatus(u.status);
          setClassIds(u.classIds);
          setChildIds(u.childIds);
        }
      } catch (e) {
        setError(errorMessage(e));
      } finally {
        setLoading(false);
      }
    })();
  }, [userId, isNew, canClasses, navigation]);

  const childCandidates = useMemo(() => {
    const term = childSearch.trim().toLowerCase();
    if (!term) {
      return [];
    }
    return allUsers
      .filter((u) => u.id !== userId && !childIds.includes(u.id))
      .filter((u) => fullName(u).toLowerCase().includes(term))
      .slice(0, 10);
  }, [allUsers, childSearch, childIds, userId]);

  async function save() {
    setError(null);
    setSaving(true);
    try {
      if (isNew) {
        if (roleId === null) {
          throw new Error('Bitte eine Rolle auswählen');
        }
        await userApi.create({
          username: username.trim(),
          password,
          firstName: firstName.trim(),
          lastName: lastName.trim(),
          roleId,
        });
      } else {
        await userApi.update(userId, { firstName: firstName.trim(), lastName: lastName.trim(), roleId, status });
        if (canClasses && original) {
          if (!sameIds(classIds, original.classIds)) {
            await schoolApi.setUserClasses(userId, classIds);
          }
          if (!sameIds(childIds, original.childIds)) {
            await schoolApi.setChildren(userId, childIds);
          }
        }
        if (password) {
          await userApi.setPassword(userId, password);
        }
        if (userId === me?.id) {
          await refreshMe();
        }
      }
      navigation.goBack();
    } catch (e) {
      setError(errorMessage(e));
      setSaving(false);
    }
  }

  function toggleClass(id: number) {
    setClassIds((prev) => (prev.includes(id) ? prev.filter((c) => c !== id) : [...prev, id]));
  }

  if (loading) {
    return <Loading />;
  }

  const passwordOk = isNew ? password.length >= 8 : password.length === 0 || password.length >= 8;
  const valid = Boolean(firstName.trim() && lastName.trim() && passwordOk && (!isNew || (username.trim() && roleId !== null)));

  return (
    <KeyboardAvoidingView behavior="padding" keyboardVerticalOffset={headerHeight} style={styles.flex}>
      <ScrollView style={styles.container} contentContainerStyle={styles.content} keyboardShouldPersistTaps="handled">
        {original?.status === 'PENDING' && (
          <Card style={styles.pendingCard}>
            <Text style={styles.pendingText}>
              Dieses Konto hat sich selbst registriert. Rolle auswählen und Status auf „Aktiv“ setzen, um es freizuschalten.
            </Text>
          </Card>
        )}

        {isNew ? (
          <>
            <TextField
              label="Benutzername"
              value={username}
              onChangeText={setUsername}
              autoCapitalize="none"
              autoCorrect={false}
            />
            <TextField label="Passwort (min. 8 Zeichen)" value={password} onChangeText={setPassword} secureTextEntry />
          </>
        ) : (
          <Text style={styles.username}>@{original?.username}</Text>
        )}
        <TextField label="Vorname" value={firstName} onChangeText={setFirstName} />
        <TextField label="Nachname" value={lastName} onChangeText={setLastName} />

        <SectionTitle>Rolle</SectionTitle>
        <ChipGroup>
          {roles.map((role) => (
            <Chip
              key={role.id}
              label={role.displayName}
              selected={roleId === role.id}
              onPress={() => setRoleId(role.id)}
            />
          ))}
        </ChipGroup>

        {!isNew && (
          <>
            <SectionTitle>Status</SectionTitle>
            <ChipGroup>
              {STATUSES.map((s) => (
                <Chip key={s} label={STATUS_LABELS[s]} selected={status === s} onPress={() => setStatus(s)} />
              ))}
            </ChipGroup>
          </>
        )}

        {!isNew && canClasses && (
          <>
            <SectionTitle>Klassen</SectionTitle>
            {classes.length === 0 ? (
              <Text style={styles.hint}>Noch keine Klassen angelegt (Verwaltung → Klassen).</Text>
            ) : (
              <ChipGroup>
                {classes.map((c) => (
                  <Chip key={c.id} label={c.name} selected={classIds.includes(c.id)} onPress={() => toggleClass(c.id)} />
                ))}
              </ChipGroup>
            )}

            <SectionTitle>Kinder (für Eltern-Konten)</SectionTitle>
            <ChipGroup>
              {childIds.map((id) => {
                const child = allUsers.find((u) => u.id === id);
                return (
                  <Chip
                    key={id}
                    label={`${child ? fullName(child) : `#${id}`}  ✕`}
                    selected
                    onPress={() => setChildIds((prev) => prev.filter((c) => c !== id))}
                  />
                );
              })}
            </ChipGroup>
            <TextField placeholder="Kind suchen und hinzufügen …" value={childSearch} onChangeText={setChildSearch} />
            <ChipGroup>
              {childCandidates.map((u) => (
                <Chip
                  key={u.id}
                  label={`+ ${fullName(u)}${u.roleDisplayName ? ` (${u.roleDisplayName})` : ''}`}
                  selected={false}
                  onPress={() => {
                    setChildIds((prev) => [...prev, u.id]);
                    setChildSearch('');
                  }}
                />
              ))}
            </ChipGroup>
          </>
        )}

        {!isNew && (
          <>
            <SectionTitle>Passwort zurücksetzen</SectionTitle>
            <TextField
              placeholder="Neues Passwort (leer lassen = unverändert)"
              value={password}
              onChangeText={setPassword}
              secureTextEntry
            />
          </>
        )}

        <ErrorText message={error} />
        <Button title={isNew ? 'Benutzer anlegen' : 'Speichern'} onPress={save} loading={saving} disabled={!valid} />
        {!isNew && status === 'DISABLED' && original?.status !== 'DISABLED' && (
          <Text style={styles.hint}>Gesperrte Benutzer werden sofort abgemeldet.</Text>
        )}
        {!isNew && password.length > 0 && password.length < 8 && (
          <Text style={styles.hint}>Das neue Passwort muss mindestens 8 Zeichen haben.</Text>
        )}
        {isNew && roleId === null && <Text style={styles.hint}>Bitte eine Rolle auswählen.</Text>}
      </ScrollView>
    </KeyboardAvoidingView>
  );
}

const styles = StyleSheet.create({
  flex: { flex: 1 },
  container: { flex: 1, backgroundColor: colors.background },
  content: { padding: spacing.lg, paddingBottom: spacing.xl * 2 },
  username: { fontSize: 16, color: colors.textMuted, marginBottom: spacing.md },
  hint: { fontSize: 13, color: colors.textMuted, marginTop: spacing.xs },
  pendingCard: { backgroundColor: '#FEF3C7', borderColor: '#FCD34D' },
  pendingText: { color: '#92400E' },
});

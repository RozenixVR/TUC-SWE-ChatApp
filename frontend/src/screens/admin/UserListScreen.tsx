import { useCallback, useLayoutEffect, useMemo, useState } from 'react';
import { FlatList, Pressable, RefreshControl, StyleSheet, Text, View } from 'react-native';

import { userApi } from '../../api';
import { errorMessage } from '../../api/client';
import type { User, UserStatus } from '../../api/types';
import { Avatar, Chip, ChipGroup, EmptyState, ErrorText, ListRow, Loading, TextField } from '../../components/ui';
import { POLL_INTERVAL_LIST_MS } from '../../config';
import { usePollingOnFocus } from '../../hooks/usePollingOnFocus';
import type { RootScreenProps } from '../../navigation/types';
import { colors, radius, spacing } from '../../theme';
import { STATUS_LABELS, fullName } from '../../utils/format';

type Filter = 'ALL' | UserStatus;

const FILTERS: { key: Filter; label: string }[] = [
  { key: 'ALL', label: 'Alle' },
  { key: 'PENDING', label: 'Wartend' },
  { key: 'ACTIVE', label: 'Aktiv' },
  { key: 'DISABLED', label: 'Gesperrt' },
];

const STATUS_COLORS: Record<UserStatus, string> = {
  PENDING: colors.warning,
  ACTIVE: colors.success,
  DISABLED: colors.danger,
};

/** Benutzeruebersicht fuer die Administration. */
export default function UserListScreen({ navigation }: RootScreenProps<'UserList'>) {
  const [users, setUsers] = useState<User[] | null>(null);
  const [filter, setFilter] = useState<Filter>('ALL');
  const [search, setSearch] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [refreshing, setRefreshing] = useState(false);

  const load = useCallback(async () => {
    try {
      setUsers(await userApi.list());
      setError(null);
    } catch (e) {
      setError(errorMessage(e));
    }
  }, []);

  usePollingOnFocus(load, POLL_INTERVAL_LIST_MS * 2);

  useLayoutEffect(() => {
    navigation.setOptions({
      headerRight: () => (
        <Pressable onPress={() => navigation.navigate('UserEdit', {})} hitSlop={12}>
          <Text style={styles.headerButton}>+ Neu</Text>
        </Pressable>
      ),
    });
  }, [navigation]);

  const visible = useMemo(() => {
    const term = search.trim().toLowerCase();
    return (users ?? [])
      .filter((u) => filter === 'ALL' || u.status === filter)
      .filter((u) => !term || `${fullName(u)} ${u.username}`.toLowerCase().includes(term));
  }, [users, filter, search]);

  async function onRefresh() {
    setRefreshing(true);
    await load();
    setRefreshing(false);
  }

  if (!users && !error) {
    return <Loading />;
  }

  return (
    <FlatList
      style={styles.container}
      data={visible}
      keyExtractor={(u) => String(u.id)}
      keyboardShouldPersistTaps="handled"
      refreshControl={<RefreshControl refreshing={refreshing} onRefresh={onRefresh} />}
      ListHeaderComponent={
        <View style={styles.header}>
          <TextField placeholder="Name oder Benutzername suchen …" value={search} onChangeText={setSearch} />
          <ChipGroup>
            {FILTERS.map((f) => (
              <Chip key={f.key} label={f.label} selected={filter === f.key} onPress={() => setFilter(f.key)} />
            ))}
          </ChipGroup>
          <ErrorText message={error} />
        </View>
      }
      ListEmptyComponent={<EmptyState text="Keine Benutzer gefunden." />}
      renderItem={({ item }) => (
        <ListRow
          title={fullName(item)}
          subtitle={`@${item.username} · ${item.roleDisplayName ?? 'keine Rolle'}`}
          left={<Avatar name={fullName(item)} size={40} />}
          right={
            <Text style={[styles.status, { color: STATUS_COLORS[item.status] }]}>{STATUS_LABELS[item.status]}</Text>
          }
          onPress={() => navigation.navigate('UserEdit', { userId: item.id })}
        />
      )}
    />
  );
}

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: colors.background },
  header: { padding: spacing.lg, paddingBottom: 0 },
  headerButton: { color: colors.primary, fontSize: 16, fontWeight: '600' },
  status: { fontSize: 12, fontWeight: '700', maxWidth: 110, textAlign: 'right', borderRadius: radius.sm },
});

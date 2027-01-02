import { useNavigation } from '@react-navigation/native';
import { useCallback, useState } from 'react';
import { FlatList, RefreshControl, StyleSheet, View } from 'react-native';

import { chatApi } from '../api';
import { errorMessage } from '../api/client';
import type { ConversationSummary } from '../api/types';
import { useAuth } from '../auth/AuthContext';
import { ConversationRow } from '../components/ConversationRow';
import { EmptyState, ErrorText, Fab, Loading } from '../components/ui';
import { POLL_INTERVAL_LIST_MS } from '../config';
import { usePollingOnFocus } from '../hooks/usePollingOnFocus';
import type { RootNavigation } from '../navigation/types';
import { colors, spacing } from '../theme';

/** Gruppenuebersicht: alle Gruppenchats und Kanaele des Benutzers. */
export default function GroupsScreen() {
  const navigation = useNavigation<RootNavigation>();
  const { user, can } = useAuth();
  const [groups, setGroups] = useState<ConversationSummary[] | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [refreshing, setRefreshing] = useState(false);

  const load = useCallback(async () => {
    try {
      const all = await chatApi.list();
      setGroups(all.filter((c) => c.type !== 'DIRECT'));
      setError(null);
    } catch (e) {
      setError(errorMessage(e));
    }
  }, []);

  usePollingOnFocus(load, POLL_INTERVAL_LIST_MS);

  async function onRefresh() {
    setRefreshing(true);
    await load();
    setRefreshing(false);
  }

  if (groups === null && !error) {
    return <Loading />;
  }

  return (
    <View style={styles.container}>
      <FlatList
        data={groups ?? []}
        keyExtractor={(item) => String(item.id)}
        renderItem={({ item }) => (
          <ConversationRow
            item={item}
            currentUserId={user?.id ?? -1}
            onPress={() => navigation.navigate('Chat', { conversationId: item.id, title: item.title })}
          />
        )}
        ListHeaderComponent={error ? <View style={styles.errorBox}><ErrorText message={error} /></View> : undefined}
        ListEmptyComponent={<EmptyState text="Du bist noch in keiner Gruppe." />}
        refreshControl={<RefreshControl refreshing={refreshing} onRefresh={onRefresh} />}
        contentContainerStyle={styles.list}
      />
      {(can('GROUP_CREATE') || can('CHANNEL_CREATE')) && (
        <Fab label="Neue Gruppe" onPress={() => navigation.navigate('CreateGroup')} />
      )}
    </View>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: colors.background },
  list: { paddingBottom: 96 },
  errorBox: { paddingHorizontal: spacing.lg },
});

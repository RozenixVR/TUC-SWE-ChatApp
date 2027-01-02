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

/** Home-Bereich: alle Direktchats und Gruppen, neueste zuerst. */
export default function HomeScreen() {
  const navigation = useNavigation<RootNavigation>();
  const { user, can } = useAuth();
  const [items, setItems] = useState<ConversationSummary[] | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [refreshing, setRefreshing] = useState(false);

  const load = useCallback(async () => {
    try {
      setItems(await chatApi.list());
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

  if (items === null && !error) {
    return <Loading />;
  }

  return (
    <View style={styles.container}>
      <FlatList
        data={items ?? []}
        keyExtractor={(item) => String(item.id)}
        renderItem={({ item }) => (
          <ConversationRow
            item={item}
            currentUserId={user?.id ?? -1}
            onPress={() => navigation.navigate('Chat', { conversationId: item.id, title: item.title })}
          />
        )}
        ListHeaderComponent={error ? <View style={styles.errorBox}><ErrorText message={error} /></View> : undefined}
        ListEmptyComponent={<EmptyState text="Noch keine Chats. Starte einen neuen Chat!" />}
        refreshControl={<RefreshControl refreshing={refreshing} onRefresh={onRefresh} />}
        contentContainerStyle={styles.list}
      />
      {can('DIRECT_MESSAGE') && <Fab label="Neuer Chat" onPress={() => navigation.navigate('NewChat')} />}
    </View>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: colors.background },
  list: { paddingBottom: 96 },
  errorBox: { paddingHorizontal: spacing.lg },
});

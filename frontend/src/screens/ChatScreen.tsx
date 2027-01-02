import { useHeaderHeight } from '@react-navigation/elements';
import { useFocusEffect } from '@react-navigation/native';
import { useCallback, useLayoutEffect, useMemo, useRef, useState } from 'react';
import {
  ActivityIndicator,
  Alert,
  FlatList,
  KeyboardAvoidingView,
  Pressable,
  StyleSheet,
  Text,
  TextInput,
  View,
} from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';

import { chatApi } from '../api';
import { errorMessage } from '../api/client';
import type { ConversationDetail, Message } from '../api/types';
import { useAuth } from '../auth/AuthContext';
import { ErrorText } from '../components/ui';
import { MESSAGE_PAGE_SIZE, POLL_INTERVAL_CHAT_MS } from '../config';
import { usePollingOnFocus } from '../hooks/usePollingOnFocus';
import type { RootScreenProps } from '../navigation/types';
import { colors, radius, spacing } from '../theme';
import { formatClock } from '../utils/format';

const MAX_LENGTH = 4000;

/** Fuegt Nachrichten ohne Duplikate zusammen, sortiert alt -> neu. */
function mergeMessages(existing: Message[], incoming: Message[]): Message[] {
  if (incoming.length === 0) {
    return existing;
  }
  const byId = new Map(existing.map((m) => [m.id, m]));
  let changed = false;
  for (const message of incoming) {
    if (!byId.has(message.id)) {
      byId.set(message.id, message);
      changed = true;
    }
  }
  return changed ? [...byId.values()].sort((a, b) => a.id - b.id) : existing;
}

/** Nachrichtenansicht mit Texteingabe und Senden-Funktion (Direkt- und Gruppenchats). */
export default function ChatScreen({ route, navigation }: RootScreenProps<'Chat'>) {
  const { conversationId } = route.params;
  const { user } = useAuth();
  const headerHeight = useHeaderHeight();
  const insets = useSafeAreaInsets();

  const [detail, setDetail] = useState<ConversationDetail | null>(null);
  const [messages, setMessages] = useState<Message[]>([]);
  const [initialLoaded, setInitialLoaded] = useState(false);
  const [hasOlder, setHasOlder] = useState(false);
  const [loadingOlder, setLoadingOlder] = useState(false);
  const [text, setText] = useState('');
  const [sending, setSending] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const newestIdRef = useRef<number | null>(null);
  const lastMarkedReadRef = useRef<number | null>(null);

  const isGroup = detail?.type === 'GROUP' || detail?.type === 'CHANNEL';

  const addMessages = useCallback((incoming: Message[]) => {
    if (incoming.length === 0) {
      return;
    }
    setMessages((prev) => mergeMessages(prev, incoming));
    const maxId = Math.max(...incoming.map((m) => m.id));
    if (newestIdRef.current === null || maxId > newestIdRef.current) {
      newestIdRef.current = maxId;
    }
  }, []);

  const markRead = useCallback(async () => {
    const newest = newestIdRef.current;
    if (newest !== null && newest !== lastMarkedReadRef.current) {
      lastMarkedReadRef.current = newest;
      try {
        await chatApi.markRead(conversationId, newest);
      } catch {
        // nicht kritisch
      }
    }
  }, [conversationId]);

  // Details (Titel, Mitglieder, Schreibrecht) bei jedem Fokus neu laden – z.B. nach Gruppenverwaltung
  useFocusEffect(
    useCallback(() => {
      chatApi
        .get(conversationId)
        .then((d) => {
          setDetail(d);
          navigation.setOptions({ title: d.title });
        })
        .catch((e) => setError(errorMessage(e)));
    }, [conversationId, navigation]),
  );

  // Zuerst die neuesten Nachrichten laden, danach nur noch neue (Polling)
  const poll = useCallback(async () => {
    try {
      const after = newestIdRef.current;
      const batch =
        after === null
          ? await chatApi.messages(conversationId, { limit: MESSAGE_PAGE_SIZE })
          : await chatApi.messages(conversationId, { after, limit: 100 });
      if (after === null) {
        setHasOlder(batch.length === MESSAGE_PAGE_SIZE);
      }
      addMessages(batch);
      setInitialLoaded(true);
      setError(null);
      await markRead();
    } catch (e) {
      setError(errorMessage(e));
    }
  }, [conversationId, addMessages, markRead]);

  usePollingOnFocus(poll, POLL_INTERVAL_CHAT_MS);

  const loadOlder = useCallback(async () => {
    if (loadingOlder || !hasOlder || messages.length === 0) {
      return;
    }
    setLoadingOlder(true);
    try {
      const older = await chatApi.messages(conversationId, { before: messages[0].id, limit: MESSAGE_PAGE_SIZE });
      setHasOlder(older.length === MESSAGE_PAGE_SIZE);
      setMessages((prev) => mergeMessages(prev, older));
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setLoadingOlder(false);
    }
  }, [conversationId, hasOlder, loadingOlder, messages]);

  async function send() {
    const content = text.trim();
    if (!content || sending) {
      return;
    }
    setSending(true);
    try {
      const message = await chatApi.send(conversationId, content);
      setText('');
      addMessages([message]);
      lastMarkedReadRef.current = message.id; // Server setzt eigene Nachrichten als gelesen
    } catch (e) {
      Alert.alert('Senden fehlgeschlagen', errorMessage(e));
    } finally {
      setSending(false);
    }
  }

  // "Info"-Button oben rechts fuer Gruppen
  useLayoutEffect(() => {
    navigation.setOptions({
      headerRight: isGroup
        ? () => (
            <Pressable onPress={() => navigation.navigate('GroupManage', { conversationId })} hitSlop={12}>
              <Text style={styles.headerButton}>Info</Text>
            </Pressable>
          )
        : undefined,
    });
  }, [navigation, isGroup, conversationId]);

  // FlatList ist "inverted": neueste Nachricht unten, Liste braucht daher neu -> alt
  const reversed = useMemo(() => [...messages].reverse(), [messages]);

  const renderItem = useCallback(
    ({ item }: { item: Message }) => {
      const own = item.senderId === user?.id;
      return (
        <View style={[styles.bubbleRow, own ? styles.rowOwn : styles.rowOther]}>
          <View style={[styles.bubble, own ? styles.bubbleOwn : styles.bubbleOther]}>
            {isGroup && !own ? <Text style={styles.sender}>{item.senderName}</Text> : null}
            <Text style={[styles.content, own && styles.contentOwn]}>{item.content}</Text>
            <Text style={[styles.time, own && styles.timeOwn]}>{formatClock(item.sentAt)}</Text>
          </View>
        </View>
      );
    },
    [isGroup, user?.id],
  );

  const readOnlyHint =
    detail && !detail.canWrite
      ? detail.type === 'CHANNEL'
        ? 'In diesem Kanal können nur Admins schreiben.'
        : 'Du kannst in dieser Unterhaltung aktuell nicht schreiben.'
      : null;

  return (
    <KeyboardAvoidingView style={styles.container} behavior="padding" keyboardVerticalOffset={headerHeight}>
      {error ? (
        <View style={styles.errorBox}>
          <ErrorText message={error} />
        </View>
      ) : null}

      {!initialLoaded ? (
        <View style={styles.center}>
          <ActivityIndicator size="large" color={colors.primary} />
        </View>
      ) : messages.length === 0 ? (
        <View style={styles.center}>
          <Text style={styles.empty}>Noch keine Nachrichten – schreib die erste!</Text>
        </View>
      ) : (
        <FlatList
          inverted
          data={reversed}
          keyExtractor={(m) => String(m.id)}
          renderItem={renderItem}
          onEndReached={loadOlder}
          onEndReachedThreshold={0.3}
          contentContainerStyle={styles.list}
          ListFooterComponent={loadingOlder ? <ActivityIndicator style={{ margin: spacing.md }} /> : undefined}
        />
      )}

      {readOnlyHint ? (
        <Text style={[styles.readOnly, { paddingBottom: spacing.md + insets.bottom }]}>{readOnlyHint}</Text>
      ) : (
        <View style={[styles.inputBar, { paddingBottom: spacing.sm + insets.bottom }]}>
          <TextInput
            style={styles.input}
            value={text}
            onChangeText={setText}
            placeholder="Nachricht schreiben …"
            placeholderTextColor={colors.textMuted}
            multiline
            maxLength={MAX_LENGTH}
          />
          <Pressable
            onPress={send}
            disabled={!text.trim() || sending}
            style={[styles.sendButton, (!text.trim() || sending) && styles.sendDisabled]}
            accessibilityLabel="Senden"
          >
            {sending ? <ActivityIndicator color="#fff" /> : <Text style={styles.sendText}>Senden</Text>}
          </Pressable>
        </View>
      )}
    </KeyboardAvoidingView>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: colors.background },
  center: { flex: 1, alignItems: 'center', justifyContent: 'center' },
  errorBox: { paddingHorizontal: spacing.lg },
  list: { padding: spacing.md },
  headerButton: { color: colors.primary, fontSize: 16, fontWeight: '600' },
  bubbleRow: { flexDirection: 'row', marginVertical: 3 },
  rowOwn: { justifyContent: 'flex-end' },
  rowOther: { justifyContent: 'flex-start' },
  bubble: { maxWidth: '80%', borderRadius: radius.lg, paddingHorizontal: spacing.md, paddingVertical: spacing.sm },
  bubbleOwn: { backgroundColor: colors.ownBubble, borderBottomRightRadius: 4 },
  bubbleOther: {
    backgroundColor: colors.otherBubble,
    borderBottomLeftRadius: 4,
    borderWidth: StyleSheet.hairlineWidth,
    borderColor: colors.border,
  },
  sender: { fontSize: 12, fontWeight: '700', color: colors.primary, marginBottom: 2 },
  content: { fontSize: 16, color: colors.text },
  contentOwn: { color: '#fff' },
  time: { fontSize: 11, color: colors.textMuted, alignSelf: 'flex-end', marginTop: 2 },
  timeOwn: { color: '#DBEAFE' },
  empty: { textAlign: 'center', color: colors.textMuted, padding: spacing.xl },
  readOnly: {
    textAlign: 'center',
    color: colors.textMuted,
    padding: spacing.md,
    backgroundColor: colors.surface,
    borderTopWidth: StyleSheet.hairlineWidth,
    borderTopColor: colors.border,
  },
  inputBar: {
    flexDirection: 'row',
    alignItems: 'flex-end',
    gap: spacing.sm,
    paddingHorizontal: spacing.md,
    paddingTop: spacing.sm,
    backgroundColor: colors.surface,
    borderTopWidth: StyleSheet.hairlineWidth,
    borderTopColor: colors.border,
  },
  input: {
    flex: 1,
    maxHeight: 120,
    minHeight: 44,
    backgroundColor: colors.background,
    borderRadius: radius.lg,
    paddingHorizontal: spacing.md,
    paddingVertical: spacing.sm,
    fontSize: 16,
    color: colors.text,
  },
  sendButton: {
    height: 44,
    paddingHorizontal: spacing.lg,
    borderRadius: radius.lg,
    backgroundColor: colors.primary,
    alignItems: 'center',
    justifyContent: 'center',
  },
  sendDisabled: { opacity: 0.5 },
  sendText: { color: '#fff', fontWeight: '700' },
});

import { StyleSheet, Text, View } from 'react-native';

import type { ConversationSummary } from '../api/types';
import { colors, spacing } from '../theme';
import { formatTime } from '../utils/format';
import { Avatar, Badge, ListRow } from './ui';

/** Eintrag in der Chatliste (Home-Bereich und Gruppenuebersicht). */
export function ConversationRow({
  item,
  currentUserId,
  onPress,
}: {
  item: ConversationSummary;
  currentUserId: number;
  onPress: () => void;
}) {
  const isGroup = item.type !== 'DIRECT';
  const last = item.lastMessage;
  let preview = isGroup ? `${item.memberCount} Mitglieder` : 'Noch keine Nachrichten';
  if (last) {
    const sender = last.senderId === currentUserId ? 'Du' : isGroup ? last.senderName.split(' ')[0] : null;
    preview = sender ? `${sender}: ${last.content}` : last.content;
  }
  const title = item.type === 'CHANNEL' ? `📢 ${item.title}` : item.title;

  return (
    <ListRow
      title={title}
      subtitle={preview}
      onPress={onPress}
      left={<Avatar name={item.title} group={isGroup} />}
      right={
        <View style={styles.right}>
          <Text style={[styles.time, item.unreadCount > 0 && styles.timeUnread]}>
            {formatTime(item.lastActivityAt)}
          </Text>
          <Badge count={item.unreadCount} />
        </View>
      }
    />
  );
}

const styles = StyleSheet.create({
  right: { alignItems: 'flex-end', gap: spacing.xs, minWidth: 48 },
  time: { fontSize: 12, color: colors.textMuted },
  timeUnread: { color: colors.primary, fontWeight: '700' },
});

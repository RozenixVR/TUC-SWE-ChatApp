import { useFocusEffect } from '@react-navigation/native';
import { useCallback, useState } from 'react';
import { Alert, ScrollView, StyleSheet, Text, View } from 'react-native';

import { chatApi, groupApi } from '../api';
import { errorMessage } from '../api/client';
import type { ConversationDetail, Member } from '../api/types';
import { useAuth } from '../auth/AuthContext';
import { Avatar, Button, Card, ErrorText, ListRow, Loading, SectionTitle, TextField } from '../components/ui';
import type { RootScreenProps } from '../navigation/types';
import { colors, radius, spacing } from '../theme';
import { fullName } from '../utils/format';

/** Gruppenverwaltung: umbenennen, Mitglieder verwalten, Admins festlegen, verlassen, loeschen. */
export default function GroupManageScreen({ route, navigation }: RootScreenProps<'GroupManage'>) {
  const { conversationId } = route.params;
  const { user } = useAuth();
  const [detail, setDetail] = useState<ConversationDetail | null>(null);
  const [name, setName] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const apply = useCallback((d: ConversationDetail) => {
    setDetail(d);
    setName(d.name ?? '');
  }, []);

  useFocusEffect(
    useCallback(() => {
      chatApi
        .get(conversationId)
        .then(apply)
        .catch((e) => setError(errorMessage(e)));
    }, [conversationId, apply]),
  );

  async function run(action: () => Promise<ConversationDetail | undefined | void>) {
    setError(null);
    setBusy(true);
    try {
      const result = await action();
      if (result) {
        apply(result);
      }
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setBusy(false);
    }
  }

  if (!detail || !user) {
    return error ? <ErrorText message={error} /> : <Loading />;
  }

  const isAdmin = detail.currentUserIsAdmin;
  const typeLabel = detail.type === 'CHANNEL' ? 'Kanal' : 'Gruppe';

  function onMemberPress(member: Member) {
    if (!isAdmin || member.userId === user?.id) {
      return;
    }
    Alert.alert(fullName(member), member.roleDisplayName ?? undefined, [
      {
        text: member.admin ? 'Admin-Rechte entziehen' : 'Zum Admin machen',
        onPress: () => run(() => groupApi.setAdmin(conversationId, member.userId, !member.admin)),
      },
      {
        text: 'Entfernen',
        style: 'destructive',
        onPress: () => run(() => groupApi.removeMember(conversationId, member.userId)),
      },
      { text: 'Abbrechen', style: 'cancel' },
    ]);
  }

  function leave() {
    Alert.alert(`${typeLabel} verlassen?`, 'Du siehst danach keine Nachrichten mehr.', [
      { text: 'Abbrechen', style: 'cancel' },
      {
        text: 'Verlassen',
        style: 'destructive',
        onPress: () =>
          run(async () => {
            await groupApi.removeMember(conversationId, user!.id);
            navigation.popToTop();
          }),
      },
    ]);
  }

  function remove() {
    Alert.alert(`${typeLabel} löschen?`, 'Alle Nachrichten werden für alle Mitglieder gelöscht.', [
      { text: 'Abbrechen', style: 'cancel' },
      {
        text: 'Löschen',
        style: 'destructive',
        onPress: () =>
          run(async () => {
            await groupApi.remove(conversationId);
            navigation.popToTop();
          }),
      },
    ]);
  }

  return (
    <ScrollView style={styles.container} contentContainerStyle={styles.content} keyboardShouldPersistTaps="handled">
      <Card>
        <Text style={styles.type}>{typeLabel}</Text>
        {isAdmin ? (
          <>
            <TextField label="Name" value={name} onChangeText={setName} maxLength={100} />
            <Button
              title="Namen speichern"
              variant="secondary"
              onPress={() => run(() => groupApi.rename(conversationId, name.trim()))}
              disabled={busy || !name.trim() || name.trim() === detail.name}
            />
          </>
        ) : (
          <Text style={styles.name}>{detail.title}</Text>
        )}
      </Card>

      <ErrorText message={error} />

      <SectionTitle>
        Mitglieder ({detail.members.length}/{detail.maxMembers})
      </SectionTitle>
      {isAdmin && <Text style={styles.hint}>Tippe auf ein Mitglied, um es zu verwalten.</Text>}
      <View style={styles.members}>
        {detail.members.map((member) => (
          <ListRow
            key={member.userId}
            title={member.userId === user.id ? `${fullName(member)} (du)` : fullName(member)}
            subtitle={member.roleDisplayName}
            left={<Avatar name={fullName(member)} size={40} />}
            right={member.admin ? <Text style={styles.adminBadge}>Admin</Text> : null}
            onPress={isAdmin && member.userId !== user.id ? () => onMemberPress(member) : undefined}
          />
        ))}
      </View>

      {isAdmin && detail.members.length < detail.maxMembers && (
        <Button
          title="Mitglieder hinzufügen"
          onPress={() =>
            navigation.navigate('AddMembers', {
              conversationId,
              memberIds: detail.members.map((m) => m.userId),
            })
          }
          disabled={busy}
        />
      )}

      <SectionTitle>Aktionen</SectionTitle>
      <Button title={`${typeLabel} verlassen`} variant="secondary" onPress={leave} disabled={busy} />
      {isAdmin && <Button title={`${typeLabel} löschen`} variant="danger" onPress={remove} disabled={busy} />}
    </ScrollView>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: colors.background },
  content: { padding: spacing.lg, paddingBottom: spacing.xl * 2 },
  type: { fontSize: 13, color: colors.textMuted, marginBottom: spacing.sm },
  name: { fontSize: 20, fontWeight: '700', color: colors.text },
  hint: { fontSize: 13, color: colors.textMuted, marginBottom: spacing.sm },
  members: { borderRadius: radius.lg, overflow: 'hidden', marginBottom: spacing.md },
  adminBadge: {
    fontSize: 12,
    fontWeight: '700',
    color: colors.primary,
    backgroundColor: colors.primaryLight,
    paddingHorizontal: spacing.sm,
    paddingVertical: 2,
    borderRadius: radius.sm,
    overflow: 'hidden',
  },
});

import { useState } from 'react';
import { StyleSheet, Text, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';

import { groupApi } from '../api';
import { errorMessage } from '../api/client';
import type { ConversationType, UserSummary } from '../api/types';
import { useAuth } from '../auth/AuthContext';
import { ContactPicker } from '../components/ContactPicker';
import { Button, Chip, ChipGroup, ErrorText, SectionTitle, TextField } from '../components/ui';
import type { RootScreenProps } from '../navigation/types';
import { colors, spacing } from '../theme';

/** Gruppenchat oder Nachrichtenkanal erstellen. Der Ersteller wird automatisch Gruppenadmin. */
export default function CreateGroupScreen({ navigation }: RootScreenProps<'CreateGroup'>) {
  const { can } = useAuth();
  const insets = useSafeAreaInsets();
  const canGroup = can('GROUP_CREATE');
  const canChannel = can('CHANNEL_CREATE');

  const [name, setName] = useState('');
  const [type, setType] = useState<ConversationType>(canGroup ? 'GROUP' : 'CHANNEL');
  const [selected, setSelected] = useState<number[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  function toggle(contact: UserSummary) {
    setSelected((prev) => (prev.includes(contact.id) ? prev.filter((id) => id !== contact.id) : [...prev, contact.id]));
  }

  async function create() {
    setError(null);
    setSaving(true);
    try {
      const group = await groupApi.create(name.trim(), type, selected);
      navigation.replace('Chat', { conversationId: group.id, title: group.title });
    } catch (e) {
      setError(errorMessage(e));
      setSaving(false);
    }
  }

  const header = (
    <View>
      <TextField label="Name" value={name} onChangeText={setName} placeholder="z.B. Klasse 5a – Elternabend" maxLength={100} />
      <SectionTitle>Typ</SectionTitle>
      <ChipGroup>
        {canGroup && <Chip label="Gruppenchat" selected={type === 'GROUP'} onPress={() => setType('GROUP')} />}
        {canChannel && <Chip label="Kanal (nur Admins schreiben)" selected={type === 'CHANNEL'} onPress={() => setType('CHANNEL')} />}
      </ChipGroup>
      <SectionTitle>Mitglieder auswählen ({selected.length + 1} inkl. dir)</SectionTitle>
    </View>
  );

  return (
    <View style={styles.container}>
      <ContactPicker mode="multi" selectedIds={selected} onSelect={toggle} header={header} />
      <View style={[styles.footer, { paddingBottom: spacing.md + insets.bottom }]}>
        <ErrorText message={error} />
        <Button title="Gruppe erstellen" onPress={create} loading={saving} disabled={!name.trim()} />
        <Text style={styles.hint}>Weitere Mitglieder kannst du später in der Gruppeninfo hinzufügen.</Text>
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: colors.background },
  footer: {
    paddingHorizontal: spacing.lg,
    paddingTop: spacing.sm,
    backgroundColor: colors.surface,
    borderTopWidth: StyleSheet.hairlineWidth,
    borderTopColor: colors.border,
  },
  hint: { fontSize: 12, color: colors.textMuted, textAlign: 'center' },
});

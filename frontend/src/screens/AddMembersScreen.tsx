import { useState } from 'react';
import { StyleSheet, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';

import { groupApi } from '../api';
import { errorMessage } from '../api/client';
import type { UserSummary } from '../api/types';
import { ContactPicker } from '../components/ContactPicker';
import { Button, ErrorText } from '../components/ui';
import type { RootScreenProps } from '../navigation/types';
import { colors, spacing } from '../theme';

/** Mitglieder in eine bestehende Gruppe einladen (nur Gruppenadmins). */
export default function AddMembersScreen({ route, navigation }: RootScreenProps<'AddMembers'>) {
  const { conversationId, memberIds } = route.params;
  const insets = useSafeAreaInsets();
  const [selected, setSelected] = useState<number[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  function toggle(contact: UserSummary) {
    setSelected((prev) => (prev.includes(contact.id) ? prev.filter((id) => id !== contact.id) : [...prev, contact.id]));
  }

  async function save() {
    setError(null);
    setSaving(true);
    try {
      await groupApi.addMembers(conversationId, selected);
      navigation.goBack();
    } catch (e) {
      setError(errorMessage(e));
      setSaving(false);
    }
  }

  return (
    <View style={styles.container}>
      <ContactPicker mode="multi" selectedIds={selected} excludeIds={memberIds} onSelect={toggle} />
      <View style={[styles.footer, { paddingBottom: spacing.md + insets.bottom }]}>
        <ErrorText message={error} />
        <Button
          title={`Hinzufügen (${selected.length})`}
          onPress={save}
          loading={saving}
          disabled={selected.length === 0}
        />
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
});

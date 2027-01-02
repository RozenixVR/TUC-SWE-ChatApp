import { useCallback, useEffect, useState } from 'react';
import { Alert, Pressable, ScrollView, StyleSheet, Text, View } from 'react-native';

import { schoolApi } from '../../api';
import { errorMessage } from '../../api/client';
import type { SchoolClass } from '../../api/types';
import { Button, Card, EmptyState, ErrorText, Loading, TextField } from '../../components/ui';
import { colors, spacing } from '../../theme';
import { fullName } from '../../utils/format';

/**
 * Klassen verwalten. Die Klassen sind die Grundlage fuer Regeln wie
 * "Lehrkraft darf nur Schueler der eigenen Klasse anschreiben".
 * Mitglieder werden im Benutzerprofil (Verwaltung -> Benutzer) zugeordnet.
 */
export default function ClassesScreen() {
  const [classes, setClasses] = useState<SchoolClass[] | null>(null);
  const [name, setName] = useState('');
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      setClasses(await schoolApi.classes());
      setError(null);
    } catch (e) {
      setError(errorMessage(e));
    }
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  async function create() {
    try {
      await schoolApi.createClass(name.trim());
      setName('');
      await load();
    } catch (e) {
      setError(errorMessage(e));
    }
  }

  function confirmDelete(schoolClass: SchoolClass) {
    Alert.alert(`Klasse ${schoolClass.name} löschen?`, 'Die Mitglieder bleiben erhalten, nur die Zuordnung entfällt.', [
      { text: 'Abbrechen', style: 'cancel' },
      {
        text: 'Löschen',
        style: 'destructive',
        onPress: async () => {
          try {
            await schoolApi.deleteClass(schoolClass.id);
            await load();
          } catch (e) {
            setError(errorMessage(e));
          }
        },
      },
    ]);
  }

  if (!classes && !error) {
    return <Loading />;
  }

  return (
    <ScrollView style={styles.container} contentContainerStyle={styles.content} keyboardShouldPersistTaps="handled">
      <Card>
        <TextField label="Neue Klasse" placeholder="z.B. 5a" value={name} onChangeText={setName} maxLength={50} />
        <Button title="Klasse anlegen" onPress={create} disabled={!name.trim()} />
      </Card>
      <ErrorText message={error} />

      {(classes ?? []).length === 0 && <EmptyState text="Noch keine Klassen angelegt." />}
      {(classes ?? []).map((schoolClass) => (
        <Card key={schoolClass.id}>
          <View style={styles.header}>
            <Text style={styles.name}>{schoolClass.name}</Text>
            <Pressable onPress={() => confirmDelete(schoolClass)} hitSlop={8}>
              <Text style={styles.delete}>Löschen</Text>
            </Pressable>
          </View>
          <Text style={styles.members}>
            {schoolClass.members.length === 0
              ? 'Keine Mitglieder – Zuordnung unter Verwaltung → Benutzer'
              : schoolClass.members.map((m) => `${fullName(m)} (${m.roleDisplayName ?? '–'})`).join('\n')}
          </Text>
        </Card>
      ))}
    </ScrollView>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: colors.background },
  content: { padding: spacing.lg, paddingBottom: spacing.xl * 2 },
  header: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center', marginBottom: spacing.sm },
  name: { fontSize: 18, fontWeight: '700', color: colors.text },
  delete: { color: colors.danger, fontWeight: '600' },
  members: { color: colors.textMuted, lineHeight: 22 },
});

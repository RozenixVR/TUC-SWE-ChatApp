import { useEffect, useMemo, useState, type ReactElement } from 'react';
import { FlatList, StyleSheet, Text, View } from 'react-native';

import { contactsApi } from '../api';
import { errorMessage } from '../api/client';
import type { UserSummary } from '../api/types';
import { colors, spacing } from '../theme';
import { fullName } from '../utils/format';
import { Avatar, EmptyState, ErrorText, ListRow, Loading, TextField } from './ui';

/**
 * Liste aller Personen, die man laut Kommunikationsregeln anschreiben darf – mit Suche.
 * mode="single": Tippen waehlt sofort aus. mode="multi": Haken setzen/entfernen.
 */
export function ContactPicker({
  mode,
  selectedIds = [],
  excludeIds = [],
  onSelect,
  header,
}: {
  mode: 'single' | 'multi';
  selectedIds?: number[];
  excludeIds?: number[];
  onSelect: (contact: UserSummary) => void;
  header?: ReactElement;
}) {
  const [contacts, setContacts] = useState<UserSummary[] | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [search, setSearch] = useState('');

  useEffect(() => {
    contactsApi
      .list()
      .then(setContacts)
      .catch((e) => setError(errorMessage(e)));
  }, []);

  const filtered = useMemo(() => {
    const term = search.trim().toLowerCase();
    return (contacts ?? [])
      .filter((c) => !excludeIds.includes(c.id))
      .filter((c) => !term || fullName(c).toLowerCase().includes(term));
  }, [contacts, excludeIds, search]);

  if (!contacts && !error) {
    return <Loading />;
  }

  return (
    <FlatList
      data={filtered}
      keyExtractor={(c) => String(c.id)}
      keyboardShouldPersistTaps="handled"
      ListHeaderComponent={
        <View style={styles.header}>
          {header}
          <TextField placeholder="Suchen …" value={search} onChangeText={setSearch} autoCorrect={false} />
          <ErrorText message={error} />
        </View>
      }
      ListEmptyComponent={<EmptyState text="Keine Personen gefunden, die du anschreiben darfst." />}
      renderItem={({ item }) => {
        const selected = selectedIds.includes(item.id);
        return (
          <ListRow
            title={fullName(item)}
            subtitle={item.roleDisplayName}
            left={<Avatar name={fullName(item)} size={40} />}
            right={mode === 'multi' ? <Text style={[styles.check, selected && styles.checked]}>{selected ? '✓' : '○'}</Text> : null}
            onPress={() => onSelect(item)}
          />
        );
      }}
    />
  );
}

const styles = StyleSheet.create({
  header: { padding: spacing.lg, paddingBottom: 0 },
  check: { fontSize: 22, color: colors.border, width: 28, textAlign: 'center' },
  checked: { color: colors.primary, fontWeight: '700' },
});

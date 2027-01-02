import { Ionicons } from '@expo/vector-icons';
import { useNavigation } from '@react-navigation/native';
import { useCallback, useState } from 'react';
import { ScrollView, StyleSheet, View } from 'react-native';

import { userApi } from '../../api';
import { useAuth } from '../../auth/AuthContext';
import { Badge, ListRow, SectionTitle } from '../../components/ui';
import { POLL_INTERVAL_LIST_MS } from '../../config';
import { usePollingOnFocus } from '../../hooks/usePollingOnFocus';
import type { RootNavigation } from '../../navigation/types';
import { colors, spacing } from '../../theme';

/** Einstieg in die Verwaltung (nur sichtbar mit USER_MANAGE, ROLE_MANAGE oder CLASS_MANAGE). */
export default function AdminScreen() {
  const navigation = useNavigation<RootNavigation>();
  const { can } = useAuth();
  const [pending, setPending] = useState(0);

  const loadPending = useCallback(async () => {
    if (!can('USER_MANAGE')) {
      return;
    }
    try {
      setPending((await userApi.list('PENDING')).length);
    } catch {
      // Anzeige ist nur ein Hinweis
    }
  }, [can]);

  usePollingOnFocus(loadPending, POLL_INTERVAL_LIST_MS * 2);

  const icon = (name: 'people-outline' | 'key-outline' | 'school-outline') => (
    <Ionicons name={name} size={24} color={colors.primary} />
  );

  return (
    <ScrollView style={styles.container}>
      <View style={styles.titleBox}>
        <SectionTitle>Schulverwaltung</SectionTitle>
      </View>
      {can('USER_MANAGE') && (
        <ListRow
          title="Benutzer"
          subtitle={pending > 0 ? `${pending} Konto/Konten warten auf Freischaltung` : 'Konten anlegen, freischalten, sperren'}
          left={icon('people-outline')}
          right={<Badge count={pending} />}
          onPress={() => navigation.navigate('UserList')}
        />
      )}
      {can('ROLE_MANAGE') && (
        <ListRow
          title="Rollen & Rechte"
          subtitle="Berechtigungen und wer wen anschreiben darf"
          left={icon('key-outline')}
          onPress={() => navigation.navigate('Roles')}
        />
      )}
      {can('CLASS_MANAGE') && (
        <ListRow
          title="Klassen"
          subtitle="Klassen anlegen (Zuordnung im Benutzerprofil)"
          left={icon('school-outline')}
          onPress={() => navigation.navigate('Classes')}
        />
      )}
    </ScrollView>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: colors.background },
  titleBox: { paddingHorizontal: spacing.lg },
});

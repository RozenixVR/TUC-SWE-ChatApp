import { useState } from 'react';
import { ScrollView, StyleSheet, Text, View } from 'react-native';

import { useAuth } from '../auth/AuthContext';
import { Avatar, Button, Card, SectionTitle } from '../components/ui';
import { API_URL } from '../config';
import { colors, spacing } from '../theme';
import { PERMISSION_LABELS, fullName } from '../utils/format';

export default function ProfileScreen() {
  const { user, logout } = useAuth();
  const [loggingOut, setLoggingOut] = useState(false);

  if (!user) {
    return null;
  }

  async function onLogout() {
    setLoggingOut(true);
    await logout();
  }

  return (
    <ScrollView style={styles.container} contentContainerStyle={styles.content}>
      <View style={styles.header}>
        <Avatar name={fullName(user)} size={80} />
        <Text style={styles.name}>{fullName(user)}</Text>
        <Text style={styles.meta}>
          @{user.username} · {user.roleDisplayName ?? 'keine Rolle'}
        </Text>
      </View>

      <SectionTitle>Meine Berechtigungen</SectionTitle>
      <Card>
        {user.permissions.length === 0 ? (
          <Text style={styles.meta}>Keine</Text>
        ) : (
          user.permissions.map((p) => (
            <Text key={p} style={styles.permission}>
              ✓ {PERMISSION_LABELS[p]}
            </Text>
          ))
        )}
      </Card>

      <Button title="Abmelden" variant="danger" onPress={onLogout} loading={loggingOut} />
      <Text style={styles.server}>Server: {API_URL}</Text>
    </ScrollView>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: colors.background },
  content: { padding: spacing.lg },
  header: { alignItems: 'center', marginVertical: spacing.xl, gap: spacing.sm },
  name: { fontSize: 22, fontWeight: '700', color: colors.text },
  meta: { fontSize: 14, color: colors.textMuted },
  permission: { fontSize: 15, color: colors.text, paddingVertical: 3 },
  server: { marginTop: spacing.lg, fontSize: 12, color: colors.textMuted, textAlign: 'center' },
});

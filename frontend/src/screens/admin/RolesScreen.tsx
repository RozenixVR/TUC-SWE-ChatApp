import { useHeaderHeight } from '@react-navigation/elements';
import { useCallback, useEffect, useState } from 'react';
import { Alert, KeyboardAvoidingView, Pressable, ScrollView, StyleSheet, Switch, Text, View } from 'react-native';

import { roleApi } from '../../api';
import { errorMessage } from '../../api/client';
import type { CommunicationRule, CommunicationScope, Permission, Role } from '../../api/types';
import { useAuth } from '../../auth/AuthContext';
import { Button, Card, Chip, ChipGroup, ErrorText, Loading, SectionTitle, TextField } from '../../components/ui';
import { colors, spacing } from '../../theme';
import { ALL_PERMISSIONS, ALL_SCOPES, PERMISSION_LABELS, SCOPE_LABELS } from '../../utils/format';

/**
 * Rollen und Berechtigungen (modular anpassbar) sowie Kommunikationsregeln
 * ("Rolle A darf Rolle B anschreiben – mit Einschränkung X").
 */
export default function RolesScreen() {
  const { refreshMe } = useAuth();
  const headerHeight = useHeaderHeight();
  const [roles, setRoles] = useState<Role[] | null>(null);
  const [rules, setRules] = useState<CommunicationRule[]>([]);
  const [drafts, setDrafts] = useState<Record<number, Permission[]>>({});
  const [error, setError] = useState<string | null>(null);

  const [newName, setNewName] = useState('');
  const [newDisplayName, setNewDisplayName] = useState('');

  const [ruleFrom, setRuleFrom] = useState<number | null>(null);
  const [ruleTo, setRuleTo] = useState<number | null>(null);
  const [ruleScope, setRuleScope] = useState<CommunicationScope>('ANY');

  const load = useCallback(async () => {
    try {
      const [roleList, ruleList] = await Promise.all([roleApi.list(), roleApi.rules()]);
      setRoles(roleList);
      setRules(ruleList);
      setDrafts(Object.fromEntries(roleList.map((r) => [r.id, r.permissions])));
      setError(null);
    } catch (e) {
      setError(errorMessage(e));
    }
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  async function run(action: () => Promise<unknown>) {
    setError(null);
    try {
      await action();
      await load();
      await refreshMe(); // falls die eigene Rolle betroffen ist
    } catch (e) {
      setError(errorMessage(e));
    }
  }

  function togglePermission(roleId: number, permission: Permission, enabled: boolean) {
    setDrafts((prev) => {
      const current = prev[roleId] ?? [];
      return {
        ...prev,
        [roleId]: enabled ? [...current, permission] : current.filter((p) => p !== permission),
      };
    });
  }

  function confirmDeleteRole(role: Role) {
    Alert.alert(`Rolle „${role.displayName}“ löschen?`, undefined, [
      { text: 'Abbrechen', style: 'cancel' },
      { text: 'Löschen', style: 'destructive', onPress: () => run(() => roleApi.remove(role.id)) },
    ]);
  }

  if (!roles) {
    return error ? <ErrorText message={error} /> : <Loading />;
  }

  return (
    <KeyboardAvoidingView behavior="padding" keyboardVerticalOffset={headerHeight} style={styles.flex}>
      <ScrollView style={styles.container} contentContainerStyle={styles.content} keyboardShouldPersistTaps="handled">
        <ErrorText message={error} />

        <SectionTitle>Rollen & Berechtigungen</SectionTitle>
        {roles.map((role) => {
          const draft = drafts[role.id] ?? role.permissions;
          const changed = [...draft].sort().join() !== [...role.permissions].sort().join();
          return (
            <Card key={role.id}>
              <View style={styles.roleHeader}>
                <View style={styles.flex}>
                  <Text style={styles.roleName}>{role.displayName}</Text>
                  <Text style={styles.roleMeta}>
                    {role.name} · {role.userCount} Benutzer
                  </Text>
                </View>
                {role.name !== 'ADMIN' && role.userCount === 0 && (
                  <Pressable onPress={() => confirmDeleteRole(role)} hitSlop={8}>
                    <Text style={styles.delete}>Löschen</Text>
                  </Pressable>
                )}
              </View>
              {ALL_PERMISSIONS.map((permission) => (
                <View key={permission} style={styles.permissionRow}>
                  <Text style={styles.permissionLabel}>{PERMISSION_LABELS[permission]}</Text>
                  <Switch
                    value={draft.includes(permission)}
                    onValueChange={(value) => togglePermission(role.id, permission, value)}
                    trackColor={{ true: colors.primary, false: colors.border }}
                  />
                </View>
              ))}
              {changed && (
                <Button
                  title="Änderungen speichern"
                  onPress={() => run(() => roleApi.update(role.id, role.displayName, draft))}
                />
              )}
            </Card>
          );
        })}

        <Card>
          <Text style={styles.roleName}>Neue Rolle</Text>
          <TextField
            label="Technischer Name (z.B. SOZIALARBEIT)"
            value={newName}
            onChangeText={(t) => setNewName(t.toUpperCase().replace(/[^A-Z0-9_]/g, ''))}
            autoCapitalize="characters"
            autoCorrect={false}
          />
          <TextField label="Anzeigename" value={newDisplayName} onChangeText={setNewDisplayName} />
          <Button
            title="Rolle anlegen"
            variant="secondary"
            disabled={newName.length < 2 || !newDisplayName.trim()}
            onPress={() =>
              run(async () => {
                await roleApi.create(newName, newDisplayName.trim(), []);
                setNewName('');
                setNewDisplayName('');
              })
            }
          />
        </Card>

        <SectionTitle>Wer darf wen anschreiben?</SectionTitle>
        <Card>
          {rules.length === 0 && <Text style={styles.roleMeta}>Keine Regeln – niemand kann Direktnachrichten senden.</Text>}
          {rules.map((rule) => (
            <View key={rule.id} style={styles.ruleRow}>
              <Text style={styles.ruleText}>
                <Text style={styles.bold}>{rule.fromRoleName}</Text> → <Text style={styles.bold}>{rule.toRoleName}</Text>
                {'\n'}
                <Text style={styles.roleMeta}>{SCOPE_LABELS[rule.scope]}</Text>
              </Text>
              <Pressable onPress={() => run(() => roleApi.deleteRule(rule.id))} hitSlop={8}>
                <Text style={styles.delete}>✕</Text>
              </Pressable>
            </View>
          ))}
        </Card>

        <Card>
          <Text style={styles.roleName}>Regel hinzufügen / ändern</Text>
          <Text style={styles.label}>Von Rolle</Text>
          <ChipGroup>
            {roles.map((r) => (
              <Chip key={r.id} label={r.displayName} selected={ruleFrom === r.id} onPress={() => setRuleFrom(r.id)} />
            ))}
          </ChipGroup>
          <Text style={styles.label}>darf anschreiben</Text>
          <ChipGroup>
            {roles.map((r) => (
              <Chip key={r.id} label={r.displayName} selected={ruleTo === r.id} onPress={() => setRuleTo(r.id)} />
            ))}
          </ChipGroup>
          <Text style={styles.label}>Einschränkung</Text>
          <ChipGroup>
            {ALL_SCOPES.map((scope) => (
              <Chip key={scope} label={SCOPE_LABELS[scope]} selected={ruleScope === scope} onPress={() => setRuleScope(scope)} />
            ))}
          </ChipGroup>
          <Button
            title="Regel speichern"
            variant="secondary"
            disabled={ruleFrom === null || ruleTo === null}
            onPress={() => run(() => roleApi.saveRule(ruleFrom!, ruleTo!, ruleScope))}
          />
        </Card>
      </ScrollView>
    </KeyboardAvoidingView>
  );
}

const styles = StyleSheet.create({
  flex: { flex: 1 },
  container: { flex: 1, backgroundColor: colors.background },
  content: { padding: spacing.lg, paddingBottom: spacing.xl * 2 },
  roleHeader: { flexDirection: 'row', alignItems: 'flex-start', marginBottom: spacing.sm },
  roleName: { fontSize: 17, fontWeight: '700', color: colors.text, marginBottom: spacing.xs },
  roleMeta: { fontSize: 13, color: colors.textMuted },
  permissionRow: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingVertical: spacing.xs,
  },
  permissionLabel: { fontSize: 15, color: colors.text, flex: 1 },
  delete: { color: colors.danger, fontWeight: '600', fontSize: 15 },
  ruleRow: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingVertical: spacing.sm,
    borderBottomWidth: StyleSheet.hairlineWidth,
    borderBottomColor: colors.border,
  },
  ruleText: { flex: 1, color: colors.text, fontSize: 15 },
  bold: { fontWeight: '700' },
  label: { fontSize: 14, color: colors.textMuted, marginBottom: spacing.xs },
});

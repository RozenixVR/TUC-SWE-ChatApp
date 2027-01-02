import { useState } from 'react';
import { KeyboardAvoidingView, ScrollView, StyleSheet, Text } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';

import { errorMessage } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import { Button, ErrorText, TextField } from '../components/ui';
import { API_URL } from '../config';
import type { RootScreenProps } from '../navigation/types';
import { colors, spacing } from '../theme';

export default function LoginScreen({ navigation }: RootScreenProps<'Login'>) {
  const { login } = useAuth();
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  async function submit() {
    if (!username.trim() || !password) {
      return;
    }
    setError(null);
    setLoading(true);
    try {
      await login(username.trim(), password);
      // Nach erfolgreichem Login wechselt der RootNavigator automatisch zur App.
    } catch (e) {
      setError(errorMessage(e));
      setLoading(false);
    }
  }

  return (
    <SafeAreaView style={styles.safe}>
      <KeyboardAvoidingView behavior="padding" style={styles.flex}>
        <ScrollView contentContainerStyle={styles.container} keyboardShouldPersistTaps="handled">
          <Text style={styles.title}>Schul-Messenger</Text>
          <Text style={styles.subtitle}>Bitte melde dich an</Text>

          <TextField
            label="Benutzername"
            value={username}
            onChangeText={setUsername}
            autoCapitalize="none"
            autoCorrect={false}
            autoComplete="username"
            returnKeyType="next"
          />
          <TextField
            label="Passwort"
            value={password}
            onChangeText={setPassword}
            secureTextEntry
            autoComplete="password"
            returnKeyType="go"
            onSubmitEditing={submit}
          />
          <ErrorText message={error} />
          <Button title="Anmelden" onPress={submit} loading={loading} disabled={!username.trim() || !password} />
          <Button title="Noch kein Konto? Registrieren" variant="link" onPress={() => navigation.navigate('Register')} />

          <Text style={styles.server}>Server: {API_URL}</Text>
        </ScrollView>
      </KeyboardAvoidingView>
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  safe: { flex: 1, backgroundColor: colors.background },
  flex: { flex: 1 },
  container: { flexGrow: 1, justifyContent: 'center', padding: spacing.xl },
  title: { fontSize: 32, fontWeight: '800', color: colors.primary, textAlign: 'center' },
  subtitle: { fontSize: 16, color: colors.textMuted, textAlign: 'center', marginBottom: spacing.xl },
  server: { marginTop: spacing.xl, fontSize: 12, color: colors.textMuted, textAlign: 'center' },
});

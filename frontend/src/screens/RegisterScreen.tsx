import { useHeaderHeight } from '@react-navigation/elements';
import { useState } from 'react';
import { Alert, KeyboardAvoidingView, ScrollView, StyleSheet, Text } from 'react-native';

import { authApi } from '../api';
import { errorMessage } from '../api/client';
import { Button, ErrorText, TextField } from '../components/ui';
import type { RootScreenProps } from '../navigation/types';
import { colors, spacing } from '../theme';

export default function RegisterScreen({ navigation }: RootScreenProps<'Register'>) {
  const [firstName, setFirstName] = useState('');
  const [lastName, setLastName] = useState('');
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [passwordRepeat, setPasswordRepeat] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  const headerHeight = useHeaderHeight();

  const complete = firstName.trim() && lastName.trim() && username.trim() && password;

  async function submit() {
    if (password !== passwordRepeat) {
      setError('Die Passwörter stimmen nicht überein');
      return;
    }
    if (password.length < 8) {
      setError('Das Passwort muss mindestens 8 Zeichen haben');
      return;
    }
    setError(null);
    setLoading(true);
    try {
      const result = await authApi.register({
        username: username.trim(),
        password,
        firstName: firstName.trim(),
        lastName: lastName.trim(),
      });
      Alert.alert('Registrierung erfolgreich', result.message, [{ text: 'OK', onPress: () => navigation.goBack() }]);
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setLoading(false);
    }
  }

  return (
    <KeyboardAvoidingView behavior="padding" keyboardVerticalOffset={headerHeight} style={styles.flex}>
      <ScrollView contentContainerStyle={styles.container} keyboardShouldPersistTaps="handled">
        <Text style={styles.hint}>
          Nach der Registrierung muss ein Schuladmin dein Konto freischalten und dir eine Rolle zuweisen.
        </Text>
        <TextField label="Vorname" value={firstName} onChangeText={setFirstName} />
        <TextField label="Nachname" value={lastName} onChangeText={setLastName} />
        <TextField
          label="Benutzername"
          value={username}
          onChangeText={setUsername}
          autoCapitalize="none"
          autoCorrect={false}
        />
        <TextField label="Passwort (min. 8 Zeichen)" value={password} onChangeText={setPassword} secureTextEntry />
        <TextField label="Passwort wiederholen" value={passwordRepeat} onChangeText={setPasswordRepeat} secureTextEntry />
        <ErrorText message={error} />
        <Button title="Registrieren" onPress={submit} loading={loading} disabled={!complete} />
      </ScrollView>
    </KeyboardAvoidingView>
  );
}

const styles = StyleSheet.create({
  flex: { flex: 1, backgroundColor: colors.background },
  container: { padding: spacing.xl },
  hint: { color: colors.textMuted, marginBottom: spacing.lg, lineHeight: 20 },
});

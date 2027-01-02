import { useState } from 'react';
import { Alert, StyleSheet, View } from 'react-native';

import { chatApi } from '../api';
import { errorMessage } from '../api/client';
import type { UserSummary } from '../api/types';
import { ContactPicker } from '../components/ContactPicker';
import { Loading } from '../components/ui';
import type { RootScreenProps } from '../navigation/types';
import { colors } from '../theme';

/** Person auswaehlen -> Direktchat oeffnen (oder neu anlegen). */
export default function NewChatScreen({ navigation }: RootScreenProps<'NewChat'>) {
  const [opening, setOpening] = useState(false);

  async function open(contact: UserSummary) {
    setOpening(true);
    try {
      const conversation = await chatApi.openDirect(contact.id);
      navigation.replace('Chat', { conversationId: conversation.id, title: conversation.title });
    } catch (e) {
      Alert.alert('Chat konnte nicht geöffnet werden', errorMessage(e));
      setOpening(false);
    }
  }

  return (
    <View style={styles.container}>
      {opening ? <Loading /> : <ContactPicker mode="single" onSelect={open} />}
    </View>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: colors.background },
});

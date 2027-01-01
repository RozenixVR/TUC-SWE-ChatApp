import { useFocusEffect } from '@react-navigation/native';
import { useCallback, useEffect, useRef } from 'react';

/**
 * Ruft `callback` sofort und danach alle `intervalMs` Millisekunden auf –
 * aber nur, solange der Bildschirm sichtbar ist. (MVP-Ersatz fuer WebSockets)
 */
export function usePollingOnFocus(callback: () => Promise<void> | void, intervalMs: number): void {
  const callbackRef = useRef(callback);
  const runningRef = useRef(false);

  useEffect(() => {
    callbackRef.current = callback;
  }, [callback]);

  useFocusEffect(
    useCallback(() => {
      let active = true;
      const tick = async () => {
        if (!active || runningRef.current) {
          return;
        }
        runningRef.current = true;
        try {
          await callbackRef.current();
        } finally {
          runningRef.current = false;
        }
      };
      void tick();
      const id = setInterval(() => void tick(), intervalMs);
      return () => {
        active = false;
        clearInterval(id);
      };
    }, [intervalMs]),
  );
}

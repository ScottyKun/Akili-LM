import { useEffect, useState } from 'react';
import { Square, Volume2 } from 'lucide-react';

const supported = typeof window !== 'undefined' && 'speechSynthesis' in window;

/** Lecture à voix haute par la synthèse vocale du navigateur (aucun envoi du texte à un service extérieur). */
const ReadAloudButton = ({ text }: { text: string }) => {
  const [speaking, setSpeaking] = useState(false);

  useEffect(() => () => {
    if (supported && speaking) window.speechSynthesis.cancel();
  }, [speaking]);

  if (!supported) return null;

  const toggle = () => {
    if (speaking) {
      window.speechSynthesis.cancel();
      setSpeaking(false);
      return;
    }
    window.speechSynthesis.cancel();
    const utterance = new SpeechSynthesisUtterance(text.replace(/\$/g, ''));
    utterance.lang = 'fr-FR';
    utterance.rate = 0.9;
    const voice = window.speechSynthesis.getVoices().find((v) => v.lang.startsWith('fr'));
    if (voice) utterance.voice = voice;
    utterance.onend = () => setSpeaking(false);
    utterance.onerror = () => setSpeaking(false);
    setSpeaking(true);
    window.speechSynthesis.speak(utterance);
  };

  return (
    <button
      type="button"
      onClick={toggle}
      aria-label={speaking ? 'Arrêter la lecture' : 'Écouter'}
      title={speaking ? 'Arrêter' : 'Écouter'}
      className="flex h-8 w-8 items-center justify-center rounded-full text-muted-foreground hover:bg-background/70 hover:text-foreground"
    >
      {speaking ? <Square className="h-4 w-4" /> : <Volume2 className="h-4 w-4" />}
    </button>
  );
};

export default ReadAloudButton;

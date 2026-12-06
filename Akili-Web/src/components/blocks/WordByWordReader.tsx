import { useEffect, useMemo, useState } from 'react';
import { ChevronLeft, ChevronRight, Pause, Play, X } from 'lucide-react';
import { Dialog, DialogContent, DialogDescription, DialogTitle } from '@/components/ui/dialog';
import { useReadingSettings } from '@/contexts/ReadingPreferencesContext';

interface WordByWordReaderProps {
  text: string;
  open: boolean;
  onOpenChange: (open: boolean) => void;
}

/**
 * Lecture mot à mot : un seul mot à l'écran, en grand, au rythme choisi dans les réglages.
 * Pause plus longue après un point ou une virgule ; flèches pour revenir ou avancer.
 */
const WordByWordReader = ({ text, open, onOpenChange }: WordByWordReaderProps) => {
  const { wordByWordSpeed } = useReadingSettings();
  const words = useMemo(() => text.split(/\s+/).filter(Boolean), [text]);
  const [index, setIndex] = useState(0);
  const [playing, setPlaying] = useState(true);

  useEffect(() => {
    if (open) {
      setIndex(0);
      setPlaying(true);
    }
  }, [open, text]);

  useEffect(() => {
    if (!open || !playing || index >= words.length - 1) return;
    const word = words[index] ?? '';
    const base = 60000 / Math.max(wordByWordSpeed, 20);
    const delay = /[.!?:;]$/.test(word) ? base * 2 : /,$/.test(word) ? base * 1.5 : base;
    const timer = window.setTimeout(() => setIndex((i) => Math.min(i + 1, words.length - 1)), delay);
    return () => window.clearTimeout(timer);
  }, [open, playing, index, words, wordByWordSpeed]);

  const done = index >= words.length - 1;
  const button = 'flex h-12 w-12 items-center justify-center rounded-full bg-secondary text-foreground disabled:opacity-40';

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="max-w-xl [&>button]:hidden">
        <DialogTitle className="sr-only">Lecture mot à mot</DialogTitle>
        <DialogDescription className="sr-only">Le texte s'affiche un mot après l'autre.</DialogDescription>
        <button
          type="button"
          onClick={() => onOpenChange(false)}
          aria-label="Fermer"
          className="absolute right-4 top-4 rounded-full p-2 text-muted-foreground hover:bg-secondary"
        >
          <X className="h-5 w-5" />
        </button>
        <div className="flex min-h-[12rem] items-center justify-center px-4 text-center" aria-live="polite">
          <span className="text-4xl font-semibold text-foreground md:text-5xl">{words[index] ?? ''}</span>
        </div>
        <div className="h-1.5 w-full overflow-hidden rounded-full bg-secondary">
          <div className="h-full bg-primary transition-all" style={{ width: `${words.length ? ((index + 1) / words.length) * 100 : 0}%` }} />
        </div>
        <div className="flex items-center justify-center gap-4 pt-2">
          <button type="button" className={button} onClick={() => setIndex((i) => Math.max(i - 1, 0))} disabled={index === 0} aria-label="Mot précédent">
            <ChevronLeft className="h-5 w-5" />
          </button>
          <button
            type="button"
            className="flex h-14 w-14 items-center justify-center rounded-full bg-primary text-primary-foreground"
            onClick={() => (done ? (setIndex(0), setPlaying(true)) : setPlaying((p) => !p))}
            aria-label={done ? 'Relire' : playing ? 'Pause' : 'Lecture'}
          >
            {playing && !done ? <Pause className="h-6 w-6" /> : <Play className="h-6 w-6" />}
          </button>
          <button
            type="button"
            className={button}
            onClick={() => setIndex((i) => Math.min(i + 1, words.length - 1))}
            disabled={done}
            aria-label="Mot suivant"
          >
            <ChevronRight className="h-5 w-5" />
          </button>
        </div>
      </DialogContent>
    </Dialog>
  );
};

export default WordByWordReader;

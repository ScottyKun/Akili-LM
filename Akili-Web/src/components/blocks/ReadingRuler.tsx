import { useRef, useState, type ReactNode } from 'react';
import { useReadingSettings } from '@/contexts/ReadingPreferencesContext';

/**
 * Règle de lecture : une bande claire suit le pointeur (ou le doigt) pour garder la ligne en cours.
 * Sans effet si le réglage est désactivé.
 */
const ReadingRuler = ({ children }: { children: ReactNode }) => {
  const { lineHighlight } = useReadingSettings();
  const ref = useRef<HTMLDivElement>(null);
  const [y, setY] = useState<number | null>(null);

  if (!lineHighlight) return <>{children}</>;

  const move = (clientY: number) => {
    const rect = ref.current?.getBoundingClientRect();
    if (rect) setY(clientY - rect.top);
  };

  return (
    <div
      ref={ref}
      className="relative"
      onPointerMove={(e) => move(e.clientY)}
      onPointerDown={(e) => move(e.clientY)}
      onPointerLeave={(e) => e.pointerType === 'mouse' && setY(null)}
    >
      {children}
      {y !== null && (
        <div
          aria-hidden
          className="pointer-events-none absolute inset-x-0 z-10 rounded-md bg-yellow-200/35 ring-1 ring-yellow-400/40 dark:bg-yellow-400/15"
          style={{ top: y, height: '2.2em', transform: 'translateY(-50%)' }}
        />
      )}
    </div>
  );
};

export default ReadingRuler;

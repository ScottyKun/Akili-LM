import { toast } from 'sonner';
import { errorMessage } from '@/lib/error-message';
import type { Subject } from '@/lib/api/types';

/** Styles et retours partagés par les écrans d'administration. */
export const input = 'rounded-xl border border-border bg-background px-3 py-2 text-sm outline-none focus:ring-2 focus:ring-ring';
export const card = 'rounded-3xl border border-border bg-card p-4';
export const notify = { onSuccess: () => toast.success('Enregistré'), onError: (e: unknown) => toast.error(errorMessage(e)) };

/** Valeurs proposées pour une nouvelle matière (le code est généré par le backend à partir du libellé). */
export const emptySubject: Subject = { code: '', label: '', icon: 'book-open', color: '#4A6FA5', sortOrder: 0, active: true };

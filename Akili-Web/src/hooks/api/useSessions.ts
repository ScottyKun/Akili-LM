import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { api } from '@/lib/api-client';
import type { SessionSummary } from '@/lib/api/types';

export const sessionsKey = (notebookId?: string) => ['sessions', notebookId ?? 'all'] as const;

/** Séances de révision de l'élève (générées par le backend à partir de ses cours). */
export const useSessions = (notebookId?: string) =>
  useQuery({
    queryKey: sessionsKey(notebookId),
    queryFn: () => api.get<SessionSummary[]>(`/api/sessions${notebookId ? `?notebookId=${notebookId}` : ''}`),
    enabled: notebookId !== '',
  });

/** Génération (de quelques secondes à quelques minutes selon le modèle local). */
export const useGenerateSession = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (request: { notebookId: string; questionCount?: number }) => api.post<SessionSummary>('/api/sessions', request),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['sessions'] }),
  });
};

export const useDeleteSession = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (sessionId: string) => api.delete(`/api/sessions/${sessionId}`),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['sessions'] }),
  });
};

/**
 * Les séances peuvent-elles être générées en ce moment ? Faux tant que le générateur n'est pas configuré
 * (en attendant le workflow) ou quand le modèle local ne répond pas : on affiche alors « bientôt disponible ».
 */
export const useSessionAvailability = () =>
  useQuery({
    queryKey: ['sessions', 'availability'],
    queryFn: () => api.get<{ available: boolean }>('/api/sessions/availability'),
    staleTime: 60 * 1000,
    select: (data) => data.available,
  });

/** Code renvoyé par le backend quand le générateur est absent ou injoignable. */
export const SESSION_UNAVAILABLE = 'generation_unavailable';

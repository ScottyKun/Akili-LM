import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { api } from '@/lib/api-client';
import { useAuth } from '@/contexts/AuthContext';
import { progressKey } from './useProgress';
import type { AnswerResult, Attempt, AttemptResult } from '@/lib/api/types';

/**
 * Tentative sur une séance de révision : démarrée (ou reprise) à l'ouverture. Toute la correction est faite par le backend ;
 * le navigateur ne connaît jamais les bonnes réponses avant d'avoir répondu.
 */
export const useStartAttempt = (sessionId: string | undefined) =>
  useQuery({
    queryKey: ['attempt', sessionId],
    queryFn: () => api.post<Attempt>(`/api/sessions/${sessionId}/attempts`),
    enabled: !!sessionId,
    staleTime: Infinity,
    gcTime: 0,
    retry: false,
  });

export const useAttemptActions = (attemptId: string | undefined) => {
  const { user } = useAuth();
  const queryClient = useQueryClient();
  const base = `/api/session-attempts/${attemptId}`;

  const answer = useMutation({
    mutationFn: (body: { questionId: string; answer: string }) => api.post<AnswerResult>(`${base}/answers`, body),
  });
  const hint = useMutation({
    mutationFn: (questionId: string) => api.post<{ questionId: string; hint: string }>(`${base}/questions/${questionId}/hint`),
  });
  const reveal = useMutation({
    mutationFn: (questionId: string) => api.post<AnswerResult>(`${base}/questions/${questionId}/reveal`),
  });
  const complete = useMutation({
    mutationFn: () => api.post<AttemptResult>(`${base}/complete`),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: progressKey(user?.id) });
      queryClient.invalidateQueries({ queryKey: ['sessions'] });
    },
  });
  const abandon = useMutation({
    mutationFn: () => api.post<Attempt>(`${base}/abandon`),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['sessions'] }),
  });

  return { answer, hint, reveal, complete, abandon };
};

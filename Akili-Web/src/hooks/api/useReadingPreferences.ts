import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { api } from '@/lib/api-client';
import { useAuth } from '@/contexts/AuthContext';
import type { ReadingPreferences } from '@/lib/api/types';

const key = (userId: string | undefined) => ['reading-preferences', userId] as const;

/** Réglages de lecture de l'élève connecté (proposés à tous les élèves). */
export const useReadingPreferences = (enabled: boolean) => {
  const { user } = useAuth();
  return useQuery({
    queryKey: key(user?.id),
    queryFn: () => api.get<ReadingPreferences>('/api/me/reading-preferences'),
    enabled: enabled && !!user,
    staleTime: 5 * 60 * 1000,
  });
};

/** Change un ou plusieurs réglages ; `null` revient au réglage par défaut. */
export const useUpdateReadingPreferences = () => {
  const { user } = useAuth();
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (values: Record<string, string | null>) => api.patch<ReadingPreferences>('/api/me/reading-preferences', { values }),
    onSuccess: (data) => queryClient.setQueryData(key(user?.id), data),
  });
};

export const useResetReadingPreferences = () => {
  const { user } = useAuth();
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: () => api.delete<ReadingPreferences>('/api/me/reading-preferences'),
    onSuccess: (data) => queryClient.setQueryData(key(user?.id), data),
  });
};

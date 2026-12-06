import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { api } from '@/lib/api-client';
import { useAuth } from '@/contexts/AuthContext';
import type { Profile, UpdateProfileRequest } from '@/lib/api/types';

export const profileKey = (userId: string | undefined) => ['profile', userId] as const;

/** Profil élève (créé côté backend au premier appel à partir des infos d'inscription). */
export const useProfile = () => {
  const { user, isAuthenticated } = useAuth();
  return useQuery({
    queryKey: profileKey(user?.id),
    queryFn: () => api.get<Profile>('/api/profiles/me'),
    enabled: isAuthenticated,
    staleTime: 60 * 1000,
  });
};

export const useUpdateProfile = () => {
  const { user } = useAuth();
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (request: UpdateProfileRequest) => api.patch<Profile>('/api/profiles/me', request),
    onSuccess: (profile) => queryClient.setQueryData(profileKey(user?.id), profile),
  });
};

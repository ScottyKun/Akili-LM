import { useQuery } from '@tanstack/react-query';
import { api } from '@/lib/api-client';
import { useAuth } from '@/contexts/AuthContext';
import type { Progress } from '@/lib/api/types';

export const progressKey = (userId: string | undefined) => ['progress', userId] as const;

export const useProgress = () => {
  const { user, isAuthenticated } = useAuth();
  return useQuery({
    queryKey: progressKey(user?.id),
    queryFn: () => api.get<Progress>('/api/progress/me'),
    enabled: isAuthenticated,
  });
};

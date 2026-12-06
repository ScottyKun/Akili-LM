import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { api } from '@/lib/api-client';
import type { Establishment, EstablishmentDetail, StaffRole } from '@/lib/api/types';

const listKey = ['admin', 'establishments'];
const detailKey = (id: string | undefined) => ['admin', 'establishment', id];

export const useEstablishments = () => useQuery({ queryKey: listKey, queryFn: () => api.get<Establishment[]>('/api/admin/establishments') });

export const useEstablishment = (id: string | undefined) =>
  useQuery({ queryKey: detailKey(id), queryFn: () => api.get<EstablishmentDetail>(`/api/admin/establishments/${id}`), enabled: !!id });

type EstablishmentInput = { name: string; city?: string | null; active?: boolean };

export const useSaveEstablishment = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ id, ...body }: EstablishmentInput & { id?: string }) =>
      id ? api.put<Establishment>(`/api/admin/establishments/${id}`, body) : api.post<Establishment>('/api/admin/establishments', body),
    onSuccess: (saved) => {
      queryClient.invalidateQueries({ queryKey: listKey });
      queryClient.invalidateQueries({ queryKey: detailKey(saved.id) });
    },
  });
};

export const useDeleteEstablishment = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (id: string) => api.delete(`/api/admin/establishments/${id}`),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: listKey });
      queryClient.invalidateQueries({ queryKey: ['admin', 'students'] });
    },
  });
};

/** Mutations sur le détail d'un établissement : la réponse est le détail à jour. */
const useDetailMutation = <V,>(id: string | undefined, call: (vars: V) => Promise<EstablishmentDetail>) => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: call,
    onSuccess: (detail) => {
      queryClient.setQueryData(detailKey(id), detail);
      queryClient.invalidateQueries({ queryKey: listKey });
      queryClient.invalidateQueries({ queryKey: ['admin', 'students'] });
    },
  });
};

export const useInviteStaff = (id: string | undefined) =>
  useDetailMutation(id, (body: { email: string; role: StaffRole; displayName?: string }) =>
    api.post<EstablishmentDetail>(`/api/admin/establishments/${id}/staff`, body),
  );

export const useRemoveStaff = (id: string | undefined) =>
  useDetailMutation(id, (staffId: string) => api.delete<EstablishmentDetail>(`/api/admin/establishments/${id}/staff/${staffId}`));

export const useSetFollowedStudents = (id: string | undefined) =>
  useDetailMutation(id, ({ staffId, userIds }: { staffId: string; userIds: string[] }) =>
    api.put<EstablishmentDetail>(`/api/admin/establishments/${id}/staff/${staffId}/students`, { userIds }),
  );

export const useAttachStudent = (id: string | undefined) =>
  useDetailMutation(id, (email: string) => api.post<EstablishmentDetail>(`/api/admin/establishments/${id}/students`, { email }));

export const useDetachStudent = (id: string | undefined) =>
  useDetailMutation(id, (userId: string) => api.delete<EstablishmentDetail>(`/api/admin/establishments/${id}/students/${userId}`));

export const staffRoleLabel: Record<StaffRole, string> = {
  SPECIALIST_TEACHER: 'Enseignant spécialisé',
  ESTABLISHMENT_MANAGER: 'Gestionnaire d’établissement',
};

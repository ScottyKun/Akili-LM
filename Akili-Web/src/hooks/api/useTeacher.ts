import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { api } from '@/lib/api-client';
import type {
  AdaptationCatalog,
  AdaptationHistoryEntry,
  StudentAdaptation,
  TeacherAccount,
  TeacherStudent,
  UpdateStudentAdaptationRequest,
} from '@/lib/api/types';

export const useTeacherAccount = () =>
  useQuery({ queryKey: ['teacher', 'me'], queryFn: () => api.get<TeacherAccount>('/api/teacher/me') });

export const useTeacherStudents = () =>
  useQuery({ queryKey: ['teacher', 'students'], queryFn: () => api.get<TeacherStudent[]>('/api/teacher/students') });

/** Besoins et réglages proposés, restreints à ce qu'autorise l'établissement de l'élève. */
export const useAdaptationCatalog = (studentId: string | undefined) =>
  useQuery({
    queryKey: ['teacher', 'catalog', studentId],
    queryFn: () => api.get<AdaptationCatalog>(`/api/teacher/adaptation/catalog?studentId=${studentId}`),
    enabled: !!studentId,
    staleTime: 10 * 60 * 1000,
  });

export const useStudentAdaptation = (studentId: string | undefined) =>
  useQuery({
    queryKey: ['teacher', 'adaptation', studentId],
    queryFn: () => api.get<StudentAdaptation>(`/api/teacher/students/${studentId}/adaptation`),
    enabled: !!studentId,
  });

export const useAdaptationHistory = (studentId: string | undefined, enabled: boolean) =>
  useQuery({
    queryKey: ['teacher', 'history', studentId],
    queryFn: () => api.get<AdaptationHistoryEntry[]>(`/api/teacher/students/${studentId}/adaptation/history`),
    enabled: !!studentId && enabled,
  });

export const useSaveStudentAdaptation = (studentId: string | undefined) => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (request: UpdateStudentAdaptationRequest) =>
      api.put<StudentAdaptation>(`/api/teacher/students/${studentId}/adaptation`, request),
    onSuccess: (data) => {
      queryClient.setQueryData(['teacher', 'adaptation', studentId], data);
      queryClient.invalidateQueries({ queryKey: ['teacher', 'students'] });
      queryClient.invalidateQueries({ queryKey: ['teacher', 'history', studentId] });
    },
  });
};

import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { api } from '@/lib/api-client';
import type {
  AdminStats,
  AdminStudent,
  AdminStudentDetail,
  Catalog,
  GameRule,
  Grade,
  LegalDocument,
  LegalDocumentType,
  Level,
  Subject,
} from '@/lib/api/types';

const invalidateCatalog = (queryClient: ReturnType<typeof useQueryClient>) => {
  queryClient.invalidateQueries({ queryKey: ['admin', 'catalog'] });
  queryClient.invalidateQueries({ queryKey: ['catalog'] });
};

export const useAdminCatalog = () =>
  useQuery({ queryKey: ['admin', 'catalog'], queryFn: () => api.get<Catalog>('/api/admin/catalog') });

/**
 * Le code d'une matière est généré par le backend à la création : il n'est envoyé que dans l'URL.
 * L'ordre (sortOrder) n'est jamais envoyé ici : il se change avec les flèches (useReorderCatalog).
 */
type SubjectInput = Omit<Subject, 'active' | 'code' | 'sortOrder'> & { code?: string; active?: boolean; sortOrder?: number };
type GradeInput = Omit<Grade, 'subjects' | 'active' | 'sortOrder'> & { active?: boolean; sortOrder?: number };

const path = (code: string) => encodeURIComponent(code);

export const useSaveSubject = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ subject, isNew }: { subject: SubjectInput; isNew: boolean }) => {
      const { code, sortOrder, ...body } = subject;
      return isNew || !code
        ? api.post<Subject>('/api/admin/catalog/subjects', body)
        : api.put<Subject>(`/api/admin/catalog/subjects/${path(code)}`, body);
    },
    onSuccess: () => invalidateCatalog(queryClient),
  });
};

export const useDeleteSubject = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (code: string) => api.delete(`/api/admin/catalog/subjects/${path(code)}`),
    onSuccess: () => invalidateCatalog(queryClient),
  });
};

export const useSaveGrade = () => {
  const queryClient = useQueryClient();
  return useMutation({
    /** {@code previousCode} : code actuel de la classe ; un {@code grade.code} différent la renomme. */
    mutationFn: ({ grade, isNew, previousCode }: { grade: GradeInput; isNew: boolean; previousCode?: string }) => {
      const body = { code: grade.code, active: grade.active };
      return isNew
        ? api.post<Grade>('/api/admin/catalog/grades', body)
        : api.put<Grade>(`/api/admin/catalog/grades/${path(previousCode ?? grade.code)}`, body);
    },
    onSuccess: () => invalidateCatalog(queryClient),
  });
};

export const useDeleteGrade = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (code: string) => api.delete(`/api/admin/catalog/grades/${path(code)}`),
    onSuccess: () => invalidateCatalog(queryClient),
  });
};

/**
 * Nouvel ordre des matières ou des classes (tous les codes, du premier au dernier). L'écran est mis à jour tout de
 * suite ; en cas d'erreur, l'ancien ordre revient.
 */
export const useReorderCatalog = (kind: 'subjects' | 'grades') => {
  const queryClient = useQueryClient();
  const key = ['admin', 'catalog'];
  return useMutation({
    mutationFn: (codes: string[]) => api.put<Catalog>(`/api/admin/catalog/${kind}/order`, { codes }),
    onMutate: async (codes: string[]) => {
      await queryClient.cancelQueries({ queryKey: key });
      const previous = queryClient.getQueryData<Catalog>(key);
      if (previous) {
        const rank = new Map(codes.map((code, i) => [code, i]));
        const sort = <T extends { code: string }>(items: T[]) =>
          [...items].sort((a, b) => (rank.get(a.code) ?? 0) - (rank.get(b.code) ?? 0));
        queryClient.setQueryData<Catalog>(key, {
          ...previous,
          [kind]: kind === 'subjects' ? sort(previous.subjects) : sort(previous.grades),
        });
      }
      return { previous };
    },
    onError: (_error, _codes, context) => {
      if (context?.previous) queryClient.setQueryData(key, context.previous);
    },
    onSettled: () => invalidateCatalog(queryClient),
  });
};

export const useSaveCurriculum = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ gradeCode, subjects }: { gradeCode: string; subjects: { subjectCode: string; defaultSelected: boolean }[] }) =>
      api.put<Grade>(`/api/admin/catalog/grades/${path(gradeCode)}/subjects`, { subjects }),
    onSuccess: () => invalidateCatalog(queryClient),
  });
};

export const useGameRules = () =>
  useQuery({ queryKey: ['admin', 'rules'], queryFn: () => api.get<GameRule[]>('/api/admin/gamification/rules') });

export const useUpdateGameRule = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ key, value }: { key: string; value: number }) =>
      api.put<GameRule>(`/api/admin/gamification/rules/${key}`, { value }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['admin', 'rules'] }),
  });
};

export const useLevels = () =>
  useQuery({ queryKey: ['admin', 'levels'], queryFn: () => api.get<Level[]>('/api/admin/gamification/levels') });

export const useSaveLevels = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (levels: Level[]) => api.put<Level[]>('/api/admin/gamification/levels', { levels }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['admin', 'levels'] }),
  });
};

export const useAllLegalDocuments = () =>
  useQuery({ queryKey: ['admin', 'legal'], queryFn: () => api.get<LegalDocument[]>('/api/admin/legal/documents') });

export const usePublishLegalDocument = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (doc: { type: LegalDocumentType; version: string; title: string; content: string }) =>
      api.post<LegalDocument>('/api/admin/legal/documents', doc),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['admin', 'legal'] });
      queryClient.invalidateQueries({ queryKey: ['legal-documents'] });
      queryClient.invalidateQueries({ queryKey: ['profile'] });
    },
  });
};

export const useAdminStats = () =>
  useQuery({ queryKey: ['admin', 'stats'], queryFn: () => api.get<AdminStats>('/api/admin/stats') });

export const useAdminStudents = (search: string, gradeCode: string) =>
  useQuery({
    queryKey: ['admin', 'students', search, gradeCode],
    queryFn: () => {
      const params = new URLSearchParams();
      if (search.trim()) params.set('search', search.trim());
      if (gradeCode) params.set('grade', gradeCode);
      const query = params.toString();
      return api.get<AdminStudent[]>(`/api/admin/students${query ? `?${query}` : ''}`);
    },
    placeholderData: (previous) => previous,
  });

export const useAdminStudent = (userId: string | undefined) =>
  useQuery({
    queryKey: ['admin', 'student', userId],
    queryFn: () => api.get<AdminStudentDetail>(`/api/admin/students/${userId}`),
    enabled: !!userId,
  });

/** Correction manuelle des XP d'un élève (support : bug, compensation). Tracée avec une note. */
export const useAdjustXp = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (body: { userId: string; amount: number; note: string }) => api.post('/api/admin/gamification/xp-adjustments', body),
    onSuccess: (_v, { userId }) => {
      queryClient.invalidateQueries({ queryKey: ['admin', 'student', userId] });
      queryClient.invalidateQueries({ queryKey: ['admin', 'students'] });
      queryClient.invalidateQueries({ queryKey: ['admin', 'stats'] });
    },
  });
};

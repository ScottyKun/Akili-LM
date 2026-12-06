import { useQuery } from '@tanstack/react-query';
import { api } from '@/lib/api-client';
import type { Catalog, Grade, Subject } from '@/lib/api/types';

/** Catalogue public (classes, programmes, matières) — servi par le backend, plus aucune liste en dur. */
export const useCatalog = () =>
  useQuery({
    queryKey: ['catalog'],
    queryFn: () => api.get<Catalog>('/api/catalog'),
    staleTime: 5 * 60 * 1000,
  });

/** Matières proposées dans une classe, dans l'ordre du programme. */
export const curriculumOf = (catalog: Catalog | undefined, gradeCode: string | null | undefined) => {
  if (!catalog || !gradeCode) return [] as { subject: Subject; defaultSelected: boolean }[];
  const grade: Grade | undefined = catalog.grades.find((g) => g.code === gradeCode);
  const byCode = new Map(catalog.subjects.map((s) => [s.code, s]));
  return (grade?.subjects ?? [])
    .map((gs) => ({ subject: byCode.get(gs.subjectCode), defaultSelected: gs.defaultSelected }))
    .filter((item): item is { subject: Subject; defaultSelected: boolean } => !!item.subject);
};

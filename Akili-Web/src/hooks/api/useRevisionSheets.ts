import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { api } from '@/lib/api-client';

/**
 * Fiches de révision (carte mentale) d'un cours :
 * - lecture de la dernière fiche : `GET /api/studio/sheets?notebookId=` (204 = pas encore de fiche) ;
 * - création : `POST /api/studio/sheets` → workflow n8n « AkiliLM - Fiches de revision ». Le backend vérifie que le
 *   cours appartient à l'élève et renvoie la fiche une fois enregistrée (30 s à 1 min).
 * Le contenu (`sheet`) est lu avec `parseMindCard` avant affichage.
 */
export interface RevisionSheetRecord {
  id: string;
  notebookId: string;
  title: string;
  sheet: unknown;
  createdAt: string;
}

export const revisionSheetKey = (notebookId?: string) => ['revision-sheet', notebookId] as const;

export const useRevisionSheet = (notebookId: string | undefined) =>
  useQuery({
    queryKey: revisionSheetKey(notebookId),
    enabled: !!notebookId,
    queryFn: async () =>
      (await api.get<RevisionSheetRecord | undefined>(`/api/studio/sheets?notebookId=${encodeURIComponent(notebookId!)}`)) ?? null,
  });

export const useRevisionSheetAvailability = () =>
  useQuery({
    queryKey: ['revision-sheet', 'availability'],
    queryFn: () => api.get<{ available: boolean }>('/api/studio/sheets/availability'),
    staleTime: 60 * 1000,
    select: (data) => data.available,
  });

export const useGenerateRevisionSheet = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (notebookId: string) => api.post<RevisionSheetRecord>('/api/studio/sheets', { notebookId }),
    onSuccess: (sheet) => queryClient.setQueryData(revisionSheetKey(sheet.notebookId), sheet),
  });
};

import { useMutation, useQueryClient } from '@tanstack/react-query';
import { toast } from 'sonner';
import { supabase } from '@/integrations/supabase/client';
import { useAuth } from '@/contexts/AuthContext';
import { api } from '@/lib/api-client';

/**
 * Suppression d'un cours :
 *  1. fichiers des sources dans le stockage Supabase (best effort : un fichier déjà absent ne bloque pas) ;
 *  2. le cours dans Supabase (sources, notes et quiz du Studio suivent par ON DELETE CASCADE ; RLS : propriétaire seulement) ;
 *  3. les séances de révision du backend liées à ce cours (les XP déjà gagnés restent acquis).
 * L'étape 3 vient en dernier : si la suppression Supabase échoue, rien n'est perdu côté backend.
 */
export const useNotebookDelete = () => {
  const queryClient = useQueryClient();
  const { user } = useAuth();

  const mutation = useMutation({
    mutationFn: async (notebookId: string) => {
      const { data: notebook, error: fetchError } = await supabase
        .from('notebooks')
        .select('id, title')
        .eq('id', notebookId)
        .single();
      if (fetchError) throw fetchError;

      const { data: sources, error: sourcesError } = await supabase
        .from('sources')
        .select('file_path')
        .eq('notebook_id', notebookId);
      if (sourcesError) throw sourcesError;

      const files = (sources ?? []).map((s) => s.file_path).filter((path): path is string => !!path);
      if (files.length > 0) {
        const { error: storageError } = await supabase.storage.from('sources').remove(files);
        if (storageError) console.warn('Fichiers du cours non supprimés du stockage :', storageError.message);
      }

      const { error: deleteError } = await supabase.from('notebooks').delete().eq('id', notebookId);
      if (deleteError) throw deleteError;

      try {
        await api.delete(`/api/sessions?notebookId=${encodeURIComponent(notebookId)}`);
      } catch (e) {
        // Le cours est déjà supprimé : des séances orphelines ne gênent pas l'élève (elles ne sont plus listées).
        console.warn('Séances du cours non supprimées côté backend :', e);
      }
      return notebook;
    },
    onSuccess: (notebook, notebookId) => {
      queryClient.invalidateQueries({ queryKey: ['notebooks', user?.id] });
      queryClient.invalidateQueries({ queryKey: ['notebook', notebookId] });
      queryClient.invalidateQueries({ queryKey: ['sources', notebookId] });
      queryClient.invalidateQueries({ queryKey: ['sessions'] });
      toast.success(`Cours « ${notebook?.title ?? 'sans titre'} » supprimé`);
    },
    onError: (error: { code?: string; message?: string }) => {
      const message =
        error?.code === 'PGRST116'
          ? 'Cours introuvable ou suppression non autorisée.'
          : error?.message?.toLowerCase().includes('network') || error?.message?.toLowerCase().includes('fetch')
            ? 'Problème de connexion. Vérifie ta connexion et réessaie.'
            : 'Impossible de supprimer le cours. Réessaie.';
      toast.error(message);
    },
  });

  return {
    deleteNotebook: mutation.mutate,
    deleteNotebookAsync: mutation.mutateAsync,
    isDeleting: mutation.isPending,
  };
};

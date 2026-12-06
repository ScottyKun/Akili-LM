import { useMutation, useQueryClient } from '@tanstack/react-query';
import { supabase } from '@/integrations/supabase/client';
import { useToast } from '@/hooks/use-toast';
import type { Source } from '@/lib/source-status';

const setStatus = (sourceId: string, processing_status: string) =>
  supabase.from('sources').update({ processing_status }).eq('id', sourceId);

const fileType = (source: Source) => (source.type === 'pdf' || source.type === 'audio' ? source.type : 'text');

/**
 * Relance l'analyse d'un document par les mêmes Edge Functions qu'à l'ajout. Le workflow n8n remet ensuite le
 * statut à « completed » par son callback. Si l'appel échoue, le document repasse en « failed » (jamais en faux succès).
 */
export const useSourceRetry = (notebookId: string | undefined) => {
  const queryClient = useQueryClient();
  const { toast } = useToast();

  return useMutation({
    mutationFn: async (source: Source) => {
      await setStatus(source.id, 'processing');
      const call = source.file_path
        ? supabase.functions.invoke('process-document', {
            body: { sourceId: source.id, filePath: source.file_path, sourceType: fileType(source) },
          })
        : source.type === 'website' && source.url
          ? supabase.functions.invoke('process-additional-sources', {
              body: { type: 'multiple-websites', notebookId, urls: [source.url], sourceIds: [source.id], timestamp: new Date().toISOString() },
            })
          : supabase.functions.invoke('process-additional-sources', {
              body: {
                type: 'copied-text',
                notebookId,
                title: source.title,
                content: source.content,
                sourceIds: [source.id],
                timestamp: new Date().toISOString(),
              },
            });
      const { error } = await call;
      if (error) {
        await setStatus(source.id, 'failed');
        throw error;
      }
    },
    onSuccess: () => toast({ title: 'Analyse relancée', description: 'Le document sera prêt dans quelques instants.' }),
    onError: () =>
      toast({
        title: 'Analyse impossible pour le moment',
        description: 'Le service d’analyse des documents ne répond pas. Réessaie un peu plus tard.',
        variant: 'destructive',
      }),
    onSettled: () => queryClient.invalidateQueries({ queryKey: ['sources', notebookId] }),
  });
};

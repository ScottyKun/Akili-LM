
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { supabase } from '@/integrations/supabase/client';
import { useToast } from '@/hooks/use-toast';

export const useNotebookGeneration = () => {
  const queryClient = useQueryClient();
  const { toast } = useToast();

  const generateNotebookContent = useMutation({
    mutationFn: async ({ notebookId, filePath, sourceType }: { 
      notebookId: string; 
      filePath?: string;
      sourceType: string;
    }) => {
      console.log('Starting notebook content generation for:', notebookId, 'with source type:', sourceType);
      
      const { data, error } = await supabase.functions.invoke('generate-notebook-content', {
        body: {
          notebookId,
          filePath,
          sourceType
        }
      });

      if (error) {
        console.error('Edge function error:', error);
        throw error;
      }

      return data;
    },
    onSuccess: (data) => {
      console.log('Notebook generation successful:', data);
      
      queryClient.invalidateQueries({ queryKey: ['notebooks'] });
      queryClient.invalidateQueries({ queryKey: ['notebook'] });
      
      toast({
        title: "Contenu préparé",
        description: "Le titre et le résumé du cours sont prêts.",
      });
    },
    onError: (error) => {
      console.error('Notebook generation failed:', error);
      
      toast({
        title: "Résumé du cours indisponible",
        description: "Le titre et le résumé n’ont pas pu être préparés. Tes documents restent utilisables.",
        variant: "destructive",
      });
    },
  });

  return {
    generateNotebookContent: generateNotebookContent.mutate,
    generateNotebookContentAsync: generateNotebookContent.mutateAsync,
    isGenerating: generateNotebookContent.isPending,
  };
};

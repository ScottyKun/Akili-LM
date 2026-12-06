import React, { useState, useCallback, useEffect } from 'react';
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { Button } from '@/components/ui/button';
import { Upload, FileText, Link, Copy } from 'lucide-react';
import MultipleWebsiteUrlsDialog from './MultipleWebsiteUrlsDialog';
import CopiedTextDialog from './CopiedTextDialog';
import { useSources } from '@/hooks/useSources';
import { useFileUpload } from '@/hooks/useFileUpload';
import { useDocumentProcessing } from '@/hooks/useDocumentProcessing';
import { useNotebookGeneration } from '@/hooks/useNotebookGeneration';
import { useToast } from '@/hooks/use-toast';
import { supabase } from '@/integrations/supabase/client';

interface AddSourcesDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  notebookId?: string;
}

const AddSourcesDialog = ({
  open,
  onOpenChange,
  notebookId
}: AddSourcesDialogProps) => {
  const [dragActive, setDragActive] = useState(false);
  const [showCopiedTextDialog, setShowCopiedTextDialog] = useState(false);
  const [showMultipleWebsiteDialog, setShowMultipleWebsiteDialog] = useState(false);
  const [isLocallyProcessing, setIsLocallyProcessing] = useState(false);

  const {
    addSourceAsync,
    updateSource,
    isAdding
  } = useSources(notebookId);

  const {
    uploadFile,
    isUploading
  } = useFileUpload();

  const {
    processDocumentAsync,
    isProcessing
  } = useDocumentProcessing();

  const {
    generateNotebookContentAsync,
    isGenerating
  } = useNotebookGeneration();

  const {
    toast
  } = useToast();

  useEffect(() => {
    if (open) {
      setIsLocallyProcessing(false);
    }
  }, [open]);

  const handleDrag = useCallback((e: React.DragEvent) => {
    e.preventDefault();
    e.stopPropagation();
    if (e.type === 'dragenter' || e.type === 'dragover') {
      setDragActive(true);
    } else if (e.type === 'dragleave') {
      setDragActive(false);
    }
  }, []);

  const handleDrop = useCallback((e: React.DragEvent) => {
    e.preventDefault();
    e.stopPropagation();
    setDragActive(false);
    if (e.dataTransfer.files && e.dataTransfer.files[0]) {
      const files = Array.from(e.dataTransfer.files);
      handleFileUpload(files);
    }
  }, []);

  const handleFileSelect = useCallback((e: React.ChangeEvent<HTMLInputElement>) => {
    if (e.target.files && e.target.files[0]) {
      const files = Array.from(e.target.files);
      handleFileUpload(files);
    }
  }, []);

  const processFileAsync = async (file: File, sourceId: string, notebookId: string) => {
    try {
      console.log('Starting file processing for:', file.name, 'source:', sourceId);
      const fileType = file.type.includes('pdf') ? 'pdf' : file.type.includes('audio') ? 'audio' : 'text';

      // Import du fichier
      updateSource({
        sourceId,
        updates: {
          processing_status: 'uploading'
        }
      });

      const filePath = await uploadFile(file, notebookId, sourceId);
      if (!filePath) {
        throw new Error('File upload failed - no file path returned');
      }
      console.log('File uploaded successfully:', filePath);

      updateSource({
        sourceId,
        updates: {
          file_path: filePath,
          processing_status: 'processing'
        }
      });

      // Lancement de l'analyse (Edge Function → workflow n8n, qui repasse le statut à « completed » par callback)
      try {
        await processDocumentAsync({
          sourceId,
          filePath,
          sourceType: fileType
        });
      } catch (processingError) {
        console.error('Document processing failed:', processingError);
        // Échec réel : on l'affiche (avant, le document était marqué « terminé » sans texte).
        updateSource({ sourceId, updates: { processing_status: 'failed' } });
        throw processingError;
      }

      // Titre et résumé du cours : un échec ici ne rend pas le document inutilisable.
      try {
        await generateNotebookContentAsync({
          notebookId,
          filePath,
          sourceType: fileType
        });
      } catch (generationError) {
        console.error('Notebook content generation failed:', generationError);
      }
    } catch (error) {
      console.error('File processing failed for:', file.name, error);
      updateSource({ sourceId, updates: { processing_status: 'failed' } });
      throw error;
    }
  };

  const handleFileUpload = async (files: File[]) => {
    if (!notebookId) {
      toast({
        title: "Erreur",
        description: "Aucun cours sélectionné",
        variant: "destructive"
      });
      return;
    }

    console.log('Processing multiple files with delay strategy:', files.length);
    setIsLocallyProcessing(true);

    try {
      const firstFile = files[0];
      const firstFileType = firstFile.type.includes('pdf') ? 'pdf' : firstFile.type.includes('audio') ? 'audio' : 'text';
      const firstSourceData = {
        notebookId,
        title: firstFile.name,
        type: firstFileType as 'pdf' | 'text' | 'website' | 'youtube' | 'audio',
        file_size: firstFile.size,
        processing_status: 'pending',
        metadata: {
          fileName: firstFile.name,
          fileType: firstFile.type
        }
      };
      
      console.log('Creating first source for:', firstFile.name);
      const firstSource = await addSourceAsync(firstSourceData);
      
      let remainingSources = [];
      
      if (files.length > 1) {
        console.log('Adding 150ms delay before creating remaining sources...');
        await new Promise(resolve => setTimeout(resolve, 150));
        
        remainingSources = await Promise.all(files.slice(1).map(async (file, index) => {
          const fileType = file.type.includes('pdf') ? 'pdf' : file.type.includes('audio') ? 'audio' : 'text';
          const sourceData = {
            notebookId,
            title: file.name,
            type: fileType as 'pdf' | 'text' | 'website' | 'youtube' | 'audio',
            file_size: file.size,
            processing_status: 'pending',
            metadata: {
              fileName: file.name,
              fileType: file.type
            }
          };
          console.log('Creating source for:', file.name);
          return await addSourceAsync(sourceData);
        }));
        
        console.log('Remaining sources created:', remainingSources.length);
      }

      const allCreatedSources = [firstSource, ...remainingSources];

      console.log('All sources created successfully:', allCreatedSources.length);

      setIsLocallyProcessing(false);
      onOpenChange(false);

      toast({
        title: "Fichiers ajoutés",
        description: `${files.length} fichier${files.length > 1 ? 's ajoutés' : ' ajouté'}, traitement en cours`
      });

      const processingPromises = files.map((file, index) => processFileAsync(file, allCreatedSources[index].id, notebookId));

      Promise.allSettled(processingPromises).then(results => {
        const successful = results.filter(r => r.status === 'fulfilled').length;
        const failed = results.filter(r => r.status === 'rejected').length;

        console.log('File processing completed:', {
          successful,
          failed
        });

        if (failed > 0) {
          toast({
            title: "Analyse impossible pour le moment",
            description: `${failed} fichier${failed > 1 ? 's n’ont' : ' n’a'} pas pu être analysé${failed > 1 ? 's' : ''}. Tu pourras relancer l’analyse depuis la liste des documents.`,
            variant: "destructive"
          });
        }
      });
    } catch (error) {
      console.error('Error creating sources:', error);
      setIsLocallyProcessing(false);
      toast({
        title: "Erreur",
        description: "Impossible d’ajouter les fichiers. Réessaie.",
        variant: "destructive"
      });
    }
  };

  const handleTextSubmit = async (title: string, content: string) => {
    if (!notebookId) return;
    setIsLocallyProcessing(true);

    let createdSourceId: string | null = null;
    try {
      const createdSource = await addSourceAsync({
        notebookId,
        title,
        type: 'text',
        content,
        processing_status: 'processing',
        metadata: {
          characterCount: content.length,
          webhookProcessed: true
        }
      });
      createdSourceId = createdSource.id;

      const { data, error } = await supabase.functions.invoke('process-additional-sources', {
        body: {
          type: 'copied-text',
          notebookId,
          title,
          content,
          sourceIds: [createdSource.id], // Pass the source ID
          timestamp: new Date().toISOString()
        }
      });

      if (error) {
        throw error;
      }

      toast({
        title: "C’est fait",
        description: "Le texte a été ajouté et part en traitement"
      });
    } catch (error) {
      console.error('Error adding text source:', error);
      if (createdSourceId) updateSource({ sourceId: createdSourceId, updates: { processing_status: 'failed' } });
      toast({
        title: createdSourceId ? "Analyse impossible pour le moment" : "Erreur",
        description: createdSourceId
          ? "Le texte est enregistré, mais son analyse n’a pas pu démarrer. Tu pourras la relancer depuis la liste des documents."
          : "Impossible d’ajouter le texte",
        variant: "destructive"
      });
    } finally {
      setIsLocallyProcessing(false);
    }

    onOpenChange(false);
  };

  const handleMultipleWebsiteSubmit = async (urls: string[]) => {
    if (!notebookId) return;
    setIsLocallyProcessing(true);

    let createdIds: string[] = [];
    try {
      console.log('Creating sources for multiple websites with delay strategy:', urls.length);
      
      const firstSource = await addSourceAsync({
        notebookId,
        title: `Site 1 : ${urls[0]}`,
        type: 'website',
        url: urls[0],
        processing_status: 'processing',
        metadata: {
          originalUrl: urls[0],
          webhookProcessed: true
        }
      });
      
      console.log('First source created:', firstSource.id);
      
      let remainingSources = [];
      
      if (urls.length > 1) {
        console.log('Adding 150ms delay before creating remaining sources...');
        await new Promise(resolve => setTimeout(resolve, 150));
        
        remainingSources = await Promise.all(urls.slice(1).map(async (url, index) => {
          return await addSourceAsync({
            notebookId,
            title: `Site ${index + 2} : ${url}`,
            type: 'website',
            url,
            processing_status: 'processing',
            metadata: {
              originalUrl: url,
              webhookProcessed: true
            }
          });
        }));
        
        console.log('Remaining sources created:', remainingSources.length);
      }

      const allCreatedSources = [firstSource, ...remainingSources];
      createdIds = allCreatedSources.map((source) => source.id);

      const { data, error } = await supabase.functions.invoke('process-additional-sources', {
        body: {
          type: 'multiple-websites',
          notebookId,
          urls,
          sourceIds: allCreatedSources.map(source => source.id), // Pass array of source IDs
          timestamp: new Date().toISOString()
        }
      });

      if (error) {
        throw error;
      }

      toast({
        title: "C’est fait",
        description: `${urls.length} site${urls.length > 1 ? 's ajoutés' : ' ajouté'}, traitement en cours`
      });

      onOpenChange(false);
    } catch (error) {
      console.error('Error adding multiple websites:', error);
      createdIds.forEach((sourceId) => updateSource({ sourceId, updates: { processing_status: 'failed' } }));
      toast({
        title: createdIds.length ? "Analyse impossible pour le moment" : "Erreur",
        description: createdIds.length
          ? "Les liens sont enregistrés, mais leur analyse n’a pas pu démarrer. Tu pourras la relancer depuis la liste des documents."
          : "Impossible d’ajouter les sites",
        variant: "destructive"
      });
    } finally {
      setIsLocallyProcessing(false);
    }
  };

  const isProcessingFiles = isLocallyProcessing;

  return (
    <>
      <Dialog open={open} onOpenChange={onOpenChange}>
        <DialogContent className="max-w-4xl max-h-[90vh] overflow-y-auto">
          <DialogHeader className="pb-4">
            <div className="flex items-center justify-between">
              <div className="flex items-center space-x-2">
                <div className="w-7 h-7">
                  <svg viewBox="0 0 100 100" xmlns="http://www.w3.org/2000/svg">
                    <polygon points="50,5 90,27.5 90,72.5 50,95 10,72.5 10,27.5" fill="#E8D4BC" opacity="0.6"/>
                    <polygon points="50,18 78,35 78,65 50,82 22,65 22,35" fill="#D4B896" opacity="0.8"/>
                    <polygon points="50,32 66,42 66,58 50,68 34,58 34,42" fill="#C4A574"/>
                    <polygon points="50,42 58,47 58,53 50,58 42,53 42,47" fill="#FFFFFF"/>
                  </svg>
                </div>
                <DialogTitle className="font-serif text-xl tracking-wide text-brand">AKILI</DialogTitle>
              </div>
            </div>
          </DialogHeader>

          <div className="space-y-6">
            <div>
              <h2 className="text-xl font-medium mb-2">Ajouter des documents</h2>
              <p className="text-muted-foreground text-sm mb-1">AKILI s’appuie sur tes documents pour t’expliquer le cours et te faire réviser.</p>
              <p className="text-muted-foreground text-xs">
                (Exemples : chapitre du manuel, fiche de cours, notes prises en classe, exercices corrigés…)
              </p>
            </div>

            <div 
              className={`border-2 border-dashed rounded-lg p-12 text-center transition-colors ${
                dragActive ? 'border-primary bg-primary/5' : 'border-border hover:border-primary/50'
              } ${isProcessingFiles ? 'opacity-50 pointer-events-none' : ''}`}
              onDragEnter={handleDrag}
              onDragLeave={handleDrag}
              onDragOver={handleDrag}
              onDrop={handleDrop}
            >
              <div className="flex flex-col items-center space-y-4">
                <div className="w-12 h-12 rounded-full flex items-center justify-center bg-secondary">
                  <Upload className="h-6 w-6 text-muted-foreground" />
                </div>
                <div>
                  <h3 className="font-medium text-foreground mb-2">
                    {isProcessingFiles ? 'Traitement des fichiers…' : 'Importer des documents'}
                  </h3>
                  <p className="text-muted-foreground text-sm">
                    {isProcessingFiles ? (
                      'Patiente pendant le traitement de tes fichiers'
                    ) : (
                      <>
                        Glisse-dépose ou{' '}
                        <button 
                          className="text-primary hover:underline" 
                          onClick={() => document.getElementById('file-upload')?.click()}
                          disabled={isProcessingFiles}
                        >
                          choisis un fichier
                        </button>{' '}
                        à importer
                      </>
                    )}
                  </p>
                </div>
                <p className="text-xs text-muted-foreground">
                  Formats acceptés : PDF, texte, Markdown, audio (ex. mp3)
                </p>
                <input
                  id="file-upload"
                  type="file"
                  multiple
                  className="hidden"
                  accept=".pdf,.txt,.md,.mp3,.wav,.m4a"
                  onChange={handleFileSelect}
                  disabled={isProcessingFiles}
                />
              </div>
            </div>

            <div className="grid grid-cols-2 gap-4">
              <Button
                variant="outline"
                className="h-auto p-4 flex flex-col items-center space-y-2"
                onClick={() => setShowMultipleWebsiteDialog(true)}
                disabled={isProcessingFiles}
              >
                <Link className="h-6 w-6 text-primary" />
                <span className="font-medium">Lien – site web</span>
                <span className="text-sm text-muted-foreground">Plusieurs liens à la fois</span>
              </Button>

              <Button
                variant="outline"
                className="h-auto p-4 flex flex-col items-center space-y-2"
                onClick={() => setShowCopiedTextDialog(true)}
                disabled={isProcessingFiles}
              >
                <Copy className="h-6 w-6 text-brand" />
                <span className="font-medium">Coller un texte</span>
                <span className="text-sm text-muted-foreground">Ajouter un texte copié</span>
              </Button>
            </div>
          </div>
        </DialogContent>
      </Dialog>

      <CopiedTextDialog 
        open={showCopiedTextDialog} 
        onOpenChange={setShowCopiedTextDialog} 
        onSubmit={handleTextSubmit} 
      />

      <MultipleWebsiteUrlsDialog 
        open={showMultipleWebsiteDialog} 
        onOpenChange={setShowMultipleWebsiteDialog} 
        onSubmit={handleMultipleWebsiteSubmit} 
      />
    </>
  );
};

export default AddSourcesDialog;

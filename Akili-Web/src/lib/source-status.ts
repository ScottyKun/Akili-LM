import type { Tables } from '@/integrations/supabase/types';

export type Source = Tables<'sources'>;

export type SourceState = 'pending' | 'uploading' | 'processing' | 'ready' | 'failed' | 'empty';

/**
 * État affiché d'un document. « empty » = marqué terminé mais sans texte : c'est ce que produisaient les
 * anciennes versions quand le traitement échouait (l'échec était maquillé en succès).
 */
export const sourceState = (source: Pick<Source, 'processing_status' | 'content'>): SourceState => {
  switch (source.processing_status) {
    case 'pending':
      return 'pending';
    case 'uploading':
      return 'uploading';
    case 'processing':
      return 'processing';
    case 'failed':
      return 'failed';
    case 'completed':
      return source.content?.trim() ? 'ready' : 'empty';
    default:
      return 'pending';
  }
};

export const sourceStateLabel: Record<SourceState, string> = {
  pending: 'En attente',
  uploading: 'Import…',
  processing: 'Analyse…',
  ready: 'Prêt',
  failed: 'Échec de l’analyse',
  empty: 'Texte non extrait',
};

export const needsRetry = (source: Pick<Source, 'processing_status' | 'content'>) => {
  const state = sourceState(source);
  return state === 'failed' || state === 'empty';
};

/** On ne peut relancer que si l'original est encore là : fichier importé, lien, ou texte collé. */
export const canRetry = (source: Pick<Source, 'file_path' | 'type' | 'url' | 'content'>) =>
  !!source.file_path || (source.type === 'website' && !!source.url) || (source.type === 'text' && !!source.content?.trim());

/** Au moins un document avec du texte : la discussion et les séances peuvent s'appuyer dessus. */
export const hasUsableSource = (sources: Pick<Source, 'processing_status' | 'content'>[] | undefined) =>
  !!sources?.some((s) => sourceState(s) === 'ready');

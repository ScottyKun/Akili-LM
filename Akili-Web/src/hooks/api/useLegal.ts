import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { api } from '@/lib/api-client';
import { useAuth } from '@/contexts/AuthContext';
import { profileKey } from './useProfile';
import type { Consent, LegalDocument, LegalDocumentSummary } from '@/lib/api/types';

/** Versions en vigueur (public : utilisé par le formulaire d'inscription). */
export const useLegalDocuments = () =>
  useQuery({
    queryKey: ['legal-documents'],
    queryFn: () => api.get<LegalDocumentSummary[]>('/api/legal/documents'),
    staleTime: 5 * 60 * 1000,
  });

export const useLegalDocument = (id: string | undefined) =>
  useQuery({
    queryKey: ['legal-document', id],
    queryFn: () => api.get<LegalDocument>(`/api/legal/documents/${id}`),
    enabled: !!id,
  });

export const useMyConsents = () => {
  const { isAuthenticated } = useAuth();
  return useQuery({
    queryKey: ['consents'],
    queryFn: () => api.get<Consent[]>('/api/consents/me'),
    enabled: isAuthenticated,
  });
};

export const useAcceptConsents = () => {
  const { user } = useAuth();
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (documentIds: string[]) => api.post<Consent[]>('/api/consents', { documentIds }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: profileKey(user?.id) });
      queryClient.invalidateQueries({ queryKey: ['consents'] });
    },
  });
};

export const legalTypeLabel: Record<LegalDocumentSummary['type'], string> = {
  TERMS: 'Conditions d’utilisation',
  PRIVACY: 'Politique de confidentialité',
  PARENTAL_CONSENT: 'Autorisation parentale',
};

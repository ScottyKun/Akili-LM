import { supabase } from '@/integrations/supabase/client';


const API_URL = (import.meta.env.VITE_API_URL || 'http://localhost:8081').replace(/\/+$/, '');

export interface ApiFieldError {
  field: string;
  message: string;
}

export class ApiError extends Error {
  constructor(
    readonly status: number,
    /** Code stable renvoyé par le backend (`not_found`, `validation_failed`, `unauthorized`…). */
    readonly code: string,
    message: string,
    readonly fieldErrors: ApiFieldError[] = [],
  ) {
    super(message);
    this.name = 'ApiError';
  }
}

interface ProblemDetail {
  status?: number;
  detail?: string;
  title?: string;
  code?: string;
  errors?: ApiFieldError[];
}

const toApiError = async (response: Response): Promise<ApiError> => {
  let problem: ProblemDetail = {};
  try {
    problem = (await response.json()) as ProblemDetail;
  } catch {
    // corps vide ou non JSON (ex. 401 renvoyé par le filtre de sécurité)
  }
  const fallback = response.status === 401 ? 'Session expirée, reconnecte-toi.' : 'Une erreur est survenue';
  return new ApiError(
    response.status,
    problem.code ?? (response.status === 401 ? 'unauthorized' : 'http_error'),
    problem.detail || fallback,
    problem.errors ?? [],
  );
};

export async function apiFetch<T>(path: string, init: RequestInit = {}): Promise<T> {
  // getSession() rafraîchit le token s'il est expiré.
  const { data } = await supabase.auth.getSession();
  const token = data.session?.access_token;

  const headers = new Headers(init.headers);
  if (token) headers.set('Authorization', `Bearer ${token}`);
  if (init.body !== undefined && !headers.has('Content-Type')) headers.set('Content-Type', 'application/json');

  const response = await fetch(`${API_URL}${path.startsWith('/') ? path : `/${path}`}`, { ...init, headers });
  if (!response.ok) throw await toApiError(response);
  if (response.status === 204) return undefined as T;
  return (await response.json()) as T;
}

const withBody = (method: string, body: unknown): RequestInit => ({
  method,
  body: body === undefined ? undefined : JSON.stringify(body),
});

export const api = {
  get: <T>(path: string) => apiFetch<T>(path),
  post: <T>(path: string, body?: unknown) => apiFetch<T>(path, withBody('POST', body)),
  patch: <T>(path: string, body?: unknown) => apiFetch<T>(path, withBody('PATCH', body)),
  put: <T>(path: string, body?: unknown) => apiFetch<T>(path, withBody('PUT', body)),
  delete: <T = void>(path: string) => apiFetch<T>(path, { method: 'DELETE' }),
};

/** Identité vue par le backend — utile pour vérifier la connexion frontend → backend. */
export interface Me {
  id: string;
  email: string | null;
  role: string;
  anonymous: boolean;
}

export const getMe = () => api.get<Me>('/api/me');

import { ApiError } from '@/lib/api-client';

/** Erreur dont le message est déjà rédigé pour l'élève (en français) et peut être affiché tel quel. */
export class AppError extends Error {
  constructor(message: string) {
    super(message);
    this.name = 'AppError';
  }
}

/** Message lisible pour l'élève à partir d'une erreur d'appel au backend ou à Supabase. */
export const errorMessage = (error: unknown) =>
  error instanceof ApiError || error instanceof AppError
    ? error.message
    : error instanceof TypeError
      ? 'Impossible de joindre le serveur AKILI. Vérifie ta connexion.'
      : 'Une erreur est survenue';

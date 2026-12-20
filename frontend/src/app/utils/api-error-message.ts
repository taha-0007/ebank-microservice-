import { HttpErrorResponse } from '@angular/common/http';

export function apiErrorMessage(error: unknown): string {
  if (error instanceof HttpErrorResponse) {
    const body: unknown = error.error;
    const message =
      typeof body === 'object' && body !== null && 'message' in body && typeof body.message === 'string'
        ? body.message
        : '';
    return message || `La requête a échoué (HTTP ${error.status}).`;
  }

  return error instanceof Error ? error.message : 'Une erreur inattendue est survenue.';
}

import { HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { MatSnackBar } from '@angular/material/snack-bar';
import { ApiError } from '../models/api-error.model';

const SUCCESS_DURATION_MS = 3000;
const ERROR_DURATION_MS = 5000;

/** Messages de confirmation et d'erreur affichés à l'utilisateur (snackbar). */
@Injectable({ providedIn: 'root' })
export class NotifyService {
  private readonly snackBar = inject(MatSnackBar);

  success(message: string): void {
    this.snackBar.open(message, 'OK', { duration: SUCCESS_DURATION_MS, panelClass: 'snack-success' });
  }

  error(message: string): void {
    this.snackBar.open(message, 'Fermer', { duration: ERROR_DURATION_MS, panelClass: 'snack-error' });
  }

  httpError(error: unknown, fallback = 'Une erreur est survenue'): void {
    this.error(extractErrorMessage(error, fallback));
  }
}

/** Extrait un message lisible d'une erreur HTTP renvoyée par l'API. */
export function extractErrorMessage(error: unknown, fallback = 'Une erreur est survenue'): string {
  if (error instanceof HttpErrorResponse) {
    if (error.status === 0) {
      return 'Serveur injoignable. Vérifiez que le backend est démarré.';
    }
    const body = error.error as Partial<ApiError> | null;
    const fieldMessages = body?.fieldErrors ? Object.values(body.fieldErrors) : [];
    if (fieldMessages.length > 0) {
      return fieldMessages.join(' · ');
    }
    if (body?.message) {
      return body.message;
    }
  }
  return fallback;
}

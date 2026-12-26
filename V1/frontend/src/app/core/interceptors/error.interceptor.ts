import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { AuthService } from '../services/auth.service';

const UNAUTHORIZED = 401;

/** Déconnecte l'utilisateur si le jeton est expiré ou invalide (HTTP 401). */
export const errorInterceptor: HttpInterceptorFn = (request, next) => {
  const auth = inject(AuthService);
  return next(request).pipe(
    catchError((error: unknown) => {
      const isAuthCall = request.url.includes('/auth/login') || request.url.includes('/auth/register');
      if (error instanceof HttpErrorResponse && error.status === UNAUTHORIZED && !isAuthCall) {
        auth.logout();
      }
      return throwError(() => error);
    }),
  );
};

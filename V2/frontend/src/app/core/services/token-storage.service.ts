import { Injectable } from '@angular/core';
import { User } from '../models/user.model';

const TOKEN_KEY = 'projectflow.token';
const USER_KEY = 'projectflow.user';
const EXPIRES_KEY = 'projectflow.expiresAt';
const MS_PER_SECOND = 1000;

/** Conserve le jeton JWT et l'utilisateur connecté dans le localStorage. */
@Injectable({ providedIn: 'root' })
export class TokenStorageService {
  save(token: string, expiresInSeconds: number, user: User): void {
    localStorage.setItem(TOKEN_KEY, token);
    localStorage.setItem(EXPIRES_KEY, String(Date.now() + expiresInSeconds * MS_PER_SECOND));
    localStorage.setItem(USER_KEY, JSON.stringify(user));
  }

  saveUser(user: User): void {
    localStorage.setItem(USER_KEY, JSON.stringify(user));
  }

  getToken(): string | null {
    const token = localStorage.getItem(TOKEN_KEY);
    const expiresAt = Number(localStorage.getItem(EXPIRES_KEY) ?? 0);
    if (!token || expiresAt < Date.now()) {
      return null;
    }
    return token;
  }

  getUser(): User | null {
    const raw = localStorage.getItem(USER_KEY);
    if (!raw || !this.getToken()) {
      return null;
    }
    try {
      return JSON.parse(raw) as User;
    } catch {
      return null;
    }
  }

  clear(): void {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(USER_KEY);
    localStorage.removeItem(EXPIRES_KEY);
  }
}

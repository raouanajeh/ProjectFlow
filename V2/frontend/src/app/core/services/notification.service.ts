import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { Observable, tap } from 'rxjs';
import { API_URL } from '../api.config';
import { AppNotification } from '../models/notification.model';

@Injectable({ providedIn: 'root' })
export class NotificationService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${API_URL}/notifications`;

  readonly unreadCount = signal(0);

  list(): Observable<AppNotification[]> {
    return this.http.get<AppNotification[]>(this.baseUrl);
  }

  refreshUnreadCount(): void {
    this.http
      .get<{ count: number }>(`${this.baseUrl}/unread-count`)
      .subscribe({ next: (result) => this.unreadCount.set(result.count), error: () => undefined });
  }

  markAsRead(id: number): Observable<AppNotification> {
    return this.http
      .patch<AppNotification>(`${this.baseUrl}/${id}/read`, {})
      .pipe(tap(() => this.unreadCount.update((count) => Math.max(0, count - 1))));
  }

  markAllAsRead(): Observable<void> {
    return this.http
      .patch<void>(`${this.baseUrl}/read-all`, {})
      .pipe(tap(() => this.unreadCount.set(0)));
  }
}

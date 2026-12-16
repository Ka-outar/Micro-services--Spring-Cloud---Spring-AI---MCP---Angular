import {HttpClient} from '@angular/common/http';
import {inject, Injectable} from '@angular/core';
import {Observable} from 'rxjs';
import {GATEWAY_URL} from '../config';
import {AppNotification} from '../model/credit.model';

@Injectable({providedIn: 'root'})
export class NotificationApi {
  private http = inject(HttpClient);
  private base = `${GATEWAY_URL}/NOTIFICATION-SERVICE/api/notifications`;

  mine(): Observable<AppNotification[]> {
    return this.http.get<AppNotification[]>(`${this.base}/mine`);
  }

  markAsRead(id: number): Observable<AppNotification> {
    return this.http.post<AppNotification>(`${this.base}/${id}/read`, {});
  }
}

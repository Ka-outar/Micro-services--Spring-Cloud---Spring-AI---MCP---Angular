import {HttpClient} from '@angular/common/http';
import {inject, Injectable} from '@angular/core';
import {Observable} from 'rxjs';
import {GATEWAY_URL} from '../config';
import {LinkCode, LinkStatus} from '../model/credit.model';

@Injectable({providedIn: 'root'})
export class TelegramApi {
  private http = inject(HttpClient);
  private base = `${GATEWAY_URL}/CREDIT-SERVICE/api/telegram`;

  status(): Observable<LinkStatus> {
    return this.http.get<LinkStatus>(`${this.base}/status`);
  }

  generateCode(): Observable<LinkCode> {
    return this.http.post<LinkCode>(`${this.base}/link-code`, {});
  }

  unlink(): Observable<void> {
    return this.http.delete<void>(`${this.base}/link`);
  }
}

import {HttpClient, HttpParams} from '@angular/common/http';
import {inject, Injectable} from '@angular/core';
import {Observable} from 'rxjs';
import {GATEWAY_URL} from '../config';
import {CreditRequest, CreditStatus, Dashboard} from '../model/credit.model';

@Injectable({providedIn: 'root'})
export class CreditApi {
  private http = inject(HttpClient);
  private base = `${GATEWAY_URL}/CREDIT-SERVICE/api/credits`;

  create(amount: number, durationMonths: number): Observable<CreditRequest> {
    return this.http.post<CreditRequest>(this.base, {amount, durationMonths});
  }

  mine(): Observable<CreditRequest[]> {
    return this.http.get<CreditRequest[]>(`${this.base}/mine`);
  }

  search(status?: CreditStatus | '', from?: string, to?: string): Observable<CreditRequest[]> {
    return this.http.get<CreditRequest[]>(this.base, {params: this.params({status, from, to})});
  }

  dashboard(from?: string, to?: string): Observable<Dashboard> {
    return this.http.get<Dashboard>(`${this.base}/dashboard`, {params: this.params({from, to})});
  }

  accept(reference: string, reason: string): Observable<CreditRequest> {
    return this.http.post<CreditRequest>(`${this.base}/${reference}/accept`, {reason});
  }

  refuse(reference: string, reason: string): Observable<CreditRequest> {
    return this.http.post<CreditRequest>(`${this.base}/${reference}/refuse`, {reason});
  }

  replayDecision(reference: string): Observable<CreditRequest> {
    return this.http.post<CreditRequest>(`${this.base}/${reference}/replay-decision`, {});
  }

  private params(values: Record<string, string | undefined>): HttpParams {
    let params = new HttpParams();
    for (const [key, value] of Object.entries(values)) {
      if (value) params = params.set(key, value);
    }
    return params;
  }
}

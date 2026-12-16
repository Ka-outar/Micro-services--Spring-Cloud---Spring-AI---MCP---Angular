import {Component, inject} from '@angular/core';
import {HttpClient} from '@angular/common/http';
import {CommonModule} from '@angular/common';
import {catchError, map, Observable, of} from 'rxjs';
import {Account, AccountListState, RequestStatus} from '../model/model';
import {LoadingService} from '../services/loading.service';

@Component({
  selector: 'app-accounts',
  imports: [
    CommonModule
  ],
  templateUrl: './accounts.html',
  styleUrl: './accounts.css',
})
export class Accounts{
  private http = inject(HttpClient);
  public loadingService = inject(LoadingService);
  accounts$ : Observable<AccountListState> =this.http.get<Account[]>("http://localhost:9999/EBANK-SERVICE/accounts")
    .pipe(
      map(value => {
        return {accounts : value, status : RequestStatus.SUCCESS}
      }),
      catchError((err, caught) => {
        return of({status : RequestStatus.ERROR, errorMessage : err.statusText});
      }),
      );

  protected readonly RequestStatus = RequestStatus;
}

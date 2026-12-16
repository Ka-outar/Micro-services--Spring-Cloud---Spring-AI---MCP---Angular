import {Component, inject} from '@angular/core';
import {RouterLink} from '@angular/router';
import {AuthService} from '../auth/auth.service';

@Component({
  selector: 'app-home',
  imports: [RouterLink],
  template: `
    <div class="container py-5" style="max-width: 720px">
      <h1 class="mb-1">Bonjour {{ auth.profile()?.name }}</h1>
      @if (auth.hasRole('CLIENT')) {
        <p class="text-secondary">Déposez une demande de crédit, suivez son traitement et recevez la décision.</p>
        <div class="d-flex flex-wrap gap-2">
          <a class="btn btn-primary" routerLink="/credits/new">Déposer une demande</a>
          <a class="btn btn-outline-primary" routerLink="/credits">Mes demandes</a>
          <a class="btn btn-outline-primary" routerLink="/notifications">Notifications</a>
          <a class="btn btn-outline-primary" routerLink="/telegram">Associer Telegram</a>
        </div>
      }
      @if (auth.hasRole('CONSEILLER')) {
        <p class="text-secondary">Suivez l'activité des demandes et traitez celles en attente.</p>
        <div class="d-flex flex-wrap gap-2">
          <a class="btn btn-primary" routerLink="/advisor/requests">Traiter les demandes</a>
          <a class="btn btn-outline-primary" routerLink="/advisor/dashboard">Tableau de bord</a>
        </div>
      }
    </div>
  `
})
export class Home {
  auth = inject(AuthService);
}

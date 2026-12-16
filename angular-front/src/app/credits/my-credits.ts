import {DatePipe, DecimalPipe} from '@angular/common';
import {Component, inject, signal} from '@angular/core';
import {RouterLink} from '@angular/router';
import {CreditApi} from './credit-api';
import {CHANNEL_LABELS, CreditRequest, errorMessage, STATUS_BADGES, STATUS_LABELS} from '../model/credit.model';

@Component({
  selector: 'app-my-credits',
  imports: [DatePipe, DecimalPipe, RouterLink],
  template: `
    <div class="container py-4">
      <div class="d-flex justify-content-between align-items-center mb-3">
        <h2 class="mb-0">Mes demandes de crédit</h2>
        <div class="d-flex gap-2">
          <button class="btn btn-outline-secondary" (click)="load()">Actualiser</button>
          <a class="btn btn-primary" routerLink="/credits/new">Nouvelle demande</a>
        </div>
      </div>
      @if (error()) {
        <div class="alert alert-danger">{{ error() }}</div>
      }
      @if (requests().length === 0 && !error()) {
        <p class="text-secondary">Aucune demande pour le moment. Déposez-en une depuis l'application ou depuis Telegram.</p>
      } @else {
        <div class="table-responsive">
          <table class="table align-middle">
            <thead>
              <tr><th>Référence</th><th>Montant</th><th>Durée</th><th>Canal</th><th>Déposée le</th><th>Statut</th><th>Motif</th></tr>
            </thead>
            <tbody>
              @for (r of requests(); track r.reference) {
                <tr>
                  <td><code>{{ r.reference }}</code></td>
                  <td>{{ r.amount | number:'1.0-2' }} MAD</td>
                  <td>{{ r.durationMonths }} mois</td>
                  <td>{{ channel[r.channel] }}</td>
                  <td>{{ r.createdAt | date:'dd/MM/yyyy HH:mm' }}</td>
                  <td><span class="badge" [class]="badge[r.status]">{{ label[r.status] }}</span></td>
                  <td>{{ r.decisionReason ?? '-' }}</td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      }
    </div>
  `
})
export class MyCredits {
  private api = inject(CreditApi);
  requests = signal<CreditRequest[]>([]);
  error = signal('');
  label = STATUS_LABELS;
  badge = STATUS_BADGES;
  channel = CHANNEL_LABELS;

  constructor() {
    this.load();
  }

  load() {
    this.api.mine().subscribe({
      next: list => {
        this.requests.set(list);
        this.error.set('');
      },
      error: err => this.error.set(errorMessage(err))
    });
  }
}

import {Component, inject, signal} from '@angular/core';
import {RouterLink} from '@angular/router';
import {CreditApi} from './credit-api';
import {CreditRequest, errorMessage} from '../model/credit.model';

@Component({
  selector: 'app-credit-form',
  imports: [RouterLink],
  template: `
    <div class="container py-4" style="max-width: 640px">
      <h2 class="mb-1">Nouvelle demande de crédit</h2>
      <p class="text-secondary">Saisissez le montant et la durée, vérifiez le récapitulatif puis confirmez le dépôt.</p>

      @if (error()) {
        <div class="alert alert-danger" role="alert">{{ error() }}</div>
      }

      @switch (step()) {
        @case ('edit') {
          <div class="card card-body">
            <label class="form-label" for="amount">Montant (MAD)</label>
            <input id="amount" class="form-control mb-3" type="number" min="1000" max="1000000" step="500"
                   [value]="amount() ?? ''" (input)="amount.set(num($event))">
            <label class="form-label" for="duration">Durée (mois)</label>
            <input id="duration" class="form-control mb-3" type="number" min="6" max="360"
                   [value]="duration() ?? ''" (input)="duration.set(num($event))">
            <div class="form-text mb-3">Montant de 1 000 à 1 000 000 MAD, durée de 6 à 360 mois.</div>
            <button class="btn btn-primary" (click)="review()">Vérifier la demande</button>
          </div>
        }
        @case ('confirm') {
          <div class="card card-body">
            <h5 class="card-title">Récapitulatif</h5>
            <dl class="row mb-3">
              <dt class="col-5">Montant</dt><dd class="col-7">{{ amount() }} MAD</dd>
              <dt class="col-5">Durée</dt><dd class="col-7">{{ duration() }} mois</dd>
            </dl>
            <div class="d-flex gap-2">
              <button class="btn btn-success" [disabled]="submitting()" (click)="confirm()">Confirmer le dépôt</button>
              <button class="btn btn-outline-secondary" [disabled]="submitting()" (click)="step.set('edit')">Modifier</button>
            </div>
          </div>
        }
        @case ('done') {
          <div class="alert alert-success">
            <h5 class="alert-heading">Demande enregistrée</h5>
            <p class="mb-1">Votre référence : <strong>{{ created()?.reference }}</strong></p>
            <p class="mb-0">Statut : En attente de décision du conseiller.</p>
          </div>
          <a class="btn btn-primary me-2" routerLink="/credits">Voir mes demandes</a>
          <button class="btn btn-outline-secondary" (click)="reset()">Nouvelle demande</button>
        }
      }
    </div>
  `
})
export class CreditForm {
  private api = inject(CreditApi);
  amount = signal<number | null>(null);
  duration = signal<number | null>(null);
  step = signal<'edit' | 'confirm' | 'done'>('edit');
  submitting = signal(false);
  error = signal('');
  created = signal<CreditRequest | null>(null);

  num(event: Event): number | null {
    const value = (event.target as HTMLInputElement).value;
    return value === '' ? null : Number(value);
  }

  review() {
    const amount = this.amount();
    const duration = this.duration();
    if (amount === null || duration === null || amount < 1000 || amount > 1000000 || duration < 6 || duration > 360) {
      this.error.set('Montant (1 000 à 1 000 000 MAD) et durée (6 à 360 mois) obligatoires.');
      return;
    }
    this.error.set('');
    this.step.set('confirm');
  }

  confirm() {
    this.submitting.set(true);
    this.api.create(this.amount()!, this.duration()!).subscribe({
      next: request => {
        this.created.set(request);
        this.step.set('done');
        this.submitting.set(false);
      },
      error: err => {
        this.error.set(errorMessage(err));
        this.step.set('edit');
        this.submitting.set(false);
      }
    });
  }

  reset() {
    this.amount.set(null);
    this.duration.set(null);
    this.error.set('');
    this.created.set(null);
    this.step.set('edit');
  }
}

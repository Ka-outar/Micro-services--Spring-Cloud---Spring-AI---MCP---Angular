import {Component, inject, signal} from '@angular/core';
import {CreditApi} from '../credits/credit-api';
import {CHANNEL_LABELS, Dashboard, DepositChannel, errorMessage} from '../model/credit.model';

@Component({
  selector: 'app-advisor-dashboard',
  template: `
    <div class="container py-4">
      <h2 class="mb-3">Tableau de bord conseiller</h2>

      <div class="card card-body mb-4">
        <div class="row g-3 align-items-end">
          <div class="col-sm-4">
            <label class="form-label" for="from">Déposées à partir du</label>
            <input id="from" type="date" class="form-control" [value]="from()" (input)="from.set(val($event))">
          </div>
          <div class="col-sm-4">
            <label class="form-label" for="to">jusqu'au</label>
            <input id="to" type="date" class="form-control" [value]="to()" (input)="to.set(val($event))">
          </div>
          <div class="col-sm-4 d-flex gap-2">
            <button class="btn btn-primary" (click)="load()">Appliquer</button>
            <button class="btn btn-outline-secondary" (click)="reset()">Réinitialiser</button>
          </div>
        </div>
      </div>

      @if (error()) {
        <div class="alert alert-danger">{{ error() }}</div>
      }
      @if (data(); as d) {
        <div class="row g-3 mb-4">
          <div class="col-6 col-lg-3"><div class="card card-body border-warning">
            <div class="text-secondary">En attente</div><div class="display-6">{{ d.pending }}</div></div></div>
          <div class="col-6 col-lg-3"><div class="card card-body border-success">
            <div class="text-secondary">Acceptées</div><div class="display-6">{{ d.accepted }}</div></div></div>
          <div class="col-6 col-lg-3"><div class="card card-body border-danger">
            <div class="text-secondary">Refusées</div><div class="display-6">{{ d.refused }}</div></div></div>
          <div class="col-6 col-lg-3"><div class="card card-body">
            <div class="text-secondary">Délai moyen de décision</div><div class="fs-3">{{ d.averageDecisionHuman }}</div></div></div>
        </div>
        <p class="text-secondary mb-1">{{ d.total }} demande(s) sur la période, tous canaux confondus :</p>
        <ul>
          @for (c of channels; track c) {
            <li>{{ channelLabel[c] }} : {{ d.byChannel[c] ?? 0 }}</li>
          }
        </ul>
      }
    </div>
  `
})
export class AdvisorDashboard {
  private api = inject(CreditApi);
  from = signal('');
  to = signal('');
  data = signal<Dashboard | null>(null);
  error = signal('');
  channels: DepositChannel[] = ['ANGULAR', 'TELEGRAM'];
  channelLabel = CHANNEL_LABELS;

  constructor() {
    this.load();
  }

  val(event: Event): string {
    return (event.target as HTMLInputElement).value;
  }

  load() {
    this.api.dashboard(this.from(), this.to()).subscribe({
      next: d => {
        this.data.set(d);
        this.error.set('');
      },
      error: err => this.error.set(errorMessage(err))
    });
  }

  reset() {
    this.from.set('');
    this.to.set('');
    this.load();
  }
}

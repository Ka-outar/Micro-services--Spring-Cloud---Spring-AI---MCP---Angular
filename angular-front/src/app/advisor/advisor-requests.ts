import {DatePipe, DecimalPipe} from '@angular/common';
import {Component, inject, signal} from '@angular/core';
import {CreditApi} from '../credits/credit-api';
import {
  CHANNEL_LABELS, CreditRequest, CreditStatus, errorMessage, STATUS_BADGES, STATUS_LABELS
} from '../model/credit.model';

@Component({
  selector: 'app-advisor-requests',
  imports: [DatePipe, DecimalPipe],
  template: `
    <div class="container py-4">
      <h2 class="mb-3">Demandes de crédit</h2>

      <div class="card card-body mb-3">
        <div class="row g-3 align-items-end">
          <div class="col-sm-3">
            <label class="form-label" for="status">Statut</label>
            <select id="status" class="form-select" (change)="status.set(val($event) === '' ? '' : asStatus(val($event)))">
              <option value="">Tous</option>
              <option value="PENDING">En attente</option>
              <option value="ACCEPTED">Acceptées</option>
              <option value="REFUSED">Refusées</option>
            </select>
          </div>
          <div class="col-sm-3">
            <label class="form-label" for="from">Déposées du</label>
            <input id="from" type="date" class="form-control" (input)="from.set(val($event))">
          </div>
          <div class="col-sm-3">
            <label class="form-label" for="to">au</label>
            <input id="to" type="date" class="form-control" (input)="to.set(val($event))">
          </div>
          <div class="col-sm-3"><button class="btn btn-primary" (click)="load()">Filtrer</button></div>
        </div>
      </div>

      @if (error()) {
        <div class="alert alert-danger">{{ error() }}</div>
      }
      @if (info()) {
        <div class="alert alert-success">{{ info() }}</div>
      }

      <div class="table-responsive">
        <table class="table align-middle">
          <thead>
            <tr><th>Référence</th><th>Client</th><th>Montant</th><th>Durée</th><th>Canal</th><th>Déposée le</th><th>Statut</th><th></th></tr>
          </thead>
          <tbody>
            @for (r of requests(); track r.reference) {
              <tr [class.table-active]="selected()?.reference === r.reference">
                <td><code>{{ r.reference }}</code></td>
                <td>{{ r.customerName }}</td>
                <td>{{ r.amount | number:'1.0-2' }} MAD</td>
                <td>{{ r.durationMonths }} mois</td>
                <td>{{ channel[r.channel] }}</td>
                <td>{{ r.createdAt | date:'dd/MM/yyyy HH:mm' }}</td>
                <td><span class="badge" [class]="badge[r.status]">{{ label[r.status] }}</span></td>
                <td class="text-end">
                  @if (r.status === 'PENDING') {
                    <button class="btn btn-sm btn-outline-primary" (click)="select(r)">Traiter</button>
                  } @else {
                    <button class="btn btn-sm btn-outline-secondary" title="Republie l'événement de décision avec le même identifiant"
                            (click)="replay(r)">Rejouer l'événement</button>
                  }
                </td>
              </tr>
            }
          </tbody>
        </table>
      </div>

      @if (selected(); as s) {
        <div class="card card-body mt-3">
          <h5 class="card-title">Traiter la demande {{ s.reference }}</h5>
          <p class="mb-2">{{ s.customerName }} · {{ s.amount | number:'1.0-2' }} MAD sur {{ s.durationMonths }} mois ({{ channel[s.channel] }})</p>
          <label class="form-label" for="reason">Motif de la décision (obligatoire)</label>
          <textarea id="reason" class="form-control mb-3" rows="2" [value]="reason()"
                    (input)="reason.set(val($event))"></textarea>
          <div class="d-flex gap-2">
            <button class="btn btn-success" (click)="decide(true)">Accepter</button>
            <button class="btn btn-danger" (click)="decide(false)">Refuser</button>
            <button class="btn btn-outline-secondary" (click)="selected.set(null)">Annuler</button>
          </div>
        </div>
      }
    </div>
  `
})
export class AdvisorRequests {
  private api = inject(CreditApi);
  requests = signal<CreditRequest[]>([]);
  selected = signal<CreditRequest | null>(null);
  status = signal<CreditStatus | ''>('');
  from = signal('');
  to = signal('');
  reason = signal('');
  error = signal('');
  info = signal('');
  label = STATUS_LABELS;
  badge = STATUS_BADGES;
  channel = CHANNEL_LABELS;

  constructor() {
    this.load();
  }

  val(event: Event): string {
    return (event.target as HTMLInputElement).value;
  }

  asStatus(value: string): CreditStatus {
    return value as CreditStatus;
  }

  load() {
    this.api.search(this.status(), this.from(), this.to()).subscribe({
      next: list => {
        this.requests.set(list);
        this.error.set('');
      },
      error: err => this.error.set(errorMessage(err))
    });
  }

  select(request: CreditRequest) {
    this.selected.set(request);
    this.reason.set('');
    this.info.set('');
  }

  decide(accept: boolean) {
    const request = this.selected();
    if (!request) return;
    const call = accept
      ? this.api.accept(request.reference, this.reason())
      : this.api.refuse(request.reference, this.reason());
    call.subscribe({
      next: updated => {
        this.info.set(`Demande ${updated.reference} ${accept ? 'acceptée' : 'refusée'}.`);
        this.error.set('');
        this.selected.set(null);
        this.load();
      },
      error: err => this.error.set(errorMessage(err))
    });
  }

  replay(request: CreditRequest) {
    this.api.replayDecision(request.reference).subscribe({
      next: () => {
        this.info.set(`Événement de décision de ${request.reference} republié (même identifiant).`);
        this.error.set('');
      },
      error: err => this.error.set(errorMessage(err))
    });
  }
}

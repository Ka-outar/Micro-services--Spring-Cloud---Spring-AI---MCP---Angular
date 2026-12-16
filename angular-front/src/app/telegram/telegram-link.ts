import {DatePipe} from '@angular/common';
import {Component, inject, signal} from '@angular/core';
import {TelegramApi} from './telegram-api';
import {errorMessage, LinkCode, LinkStatus} from '../model/credit.model';

@Component({
  selector: 'app-telegram-link',
  imports: [DatePipe],
  template: `
    <div class="container py-4" style="max-width: 640px">
      <h2 class="mb-1">Associer mon compte Telegram</h2>
      <p class="text-secondary">
        Le chatbot dépose vos demandes de crédit au nom de votre identité E-Bank vérifiée.
        L'association se fait depuis cette session authentifiée.
      </p>
      @if (error()) {
        <div class="alert alert-danger">{{ error() }}</div>
      }
      @if (status()?.linked) {
        <div class="alert alert-success">
          Compte Telegram associé le {{ status()?.linkedAt | date:'dd/MM/yyyy HH:mm' }}.
        </div>
        <button class="btn btn-outline-danger" (click)="unlink()">Dissocier</button>
      } @else {
        <div class="card card-body">
          @if (code()) {
            <p class="mb-1">Envoyez ce message à votre bot Telegram :</p>
            <p class="fs-3 mb-1"><code>/link {{ code()?.code }}</code></p>
            <p class="text-secondary mb-3">Code valable jusqu'à {{ code()?.expiresAt | date:'HH:mm' }}, à usage unique.</p>
            <div class="d-flex gap-2">
              <button class="btn btn-outline-secondary" (click)="refresh()">J'ai envoyé le code, actualiser</button>
              <button class="btn btn-outline-primary" (click)="generate()">Nouveau code</button>
            </div>
          } @else {
            <p>Aucun compte Telegram associé pour le moment.</p>
            <button class="btn btn-primary align-self-start" (click)="generate()">Générer un code</button>
          }
        </div>
      }
    </div>
  `
})
export class TelegramLink {
  private api = inject(TelegramApi);
  status = signal<LinkStatus | null>(null);
  code = signal<LinkCode | null>(null);
  error = signal('');

  constructor() {
    this.refresh();
  }

  refresh() {
    this.api.status().subscribe({
      next: status => {
        this.status.set(status);
        this.error.set('');
      },
      error: err => this.error.set(errorMessage(err))
    });
  }

  generate() {
    this.api.generateCode().subscribe({
      next: code => this.code.set(code),
      error: err => this.error.set(errorMessage(err))
    });
  }

  unlink() {
    this.api.unlink().subscribe({
      next: () => {
        this.code.set(null);
        this.refresh();
      },
      error: err => this.error.set(errorMessage(err))
    });
  }
}

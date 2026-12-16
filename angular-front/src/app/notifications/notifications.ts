import {DatePipe} from '@angular/common';
import {Component, inject, signal} from '@angular/core';
import {NotificationApi} from './notification-api';
import {AppNotification} from '../model/credit.model';
import {errorMessage} from '../model/credit.model';

@Component({
  selector: 'app-notifications',
  imports: [DatePipe],
  template: `
    <div class="container py-4" style="max-width: 800px">
      <div class="d-flex justify-content-between align-items-center mb-3">
        <h2 class="mb-0">Mes notifications</h2>
        <button class="btn btn-outline-secondary" (click)="load()">Actualiser</button>
      </div>
      @if (error()) {
        <div class="alert alert-danger">{{ error() }}</div>
      }
      @if (notifications().length === 0 && !error()) {
        <p class="text-secondary">Aucune notification. Vous serez prévenu dès qu'une décision est prise sur l'une de vos demandes.</p>
      }
      <div class="list-group">
        @for (n of notifications(); track n.id) {
          <div class="list-group-item d-flex justify-content-between align-items-start"
               [class.list-group-item-light]="n.seen">
            <div>
              <div [class.fw-semibold]="!n.seen">{{ n.message }}</div>
              <small class="text-secondary">{{ n.reference }} · {{ n.createdAt | date:'dd/MM/yyyy HH:mm' }}</small>
            </div>
            @if (!n.seen) {
              <button class="btn btn-sm btn-outline-primary" (click)="markAsRead(n)">Marquer comme lue</button>
            }
          </div>
        }
      </div>
    </div>
  `
})
export class Notifications {
  private api = inject(NotificationApi);
  notifications = signal<AppNotification[]>([]);
  error = signal('');

  constructor() {
    this.load();
  }

  load() {
    this.api.mine().subscribe({
      next: list => {
        this.notifications.set(list);
        this.error.set('');
      },
      error: err => this.error.set(errorMessage(err))
    });
  }

  markAsRead(notification: AppNotification) {
    this.api.markAsRead(notification.id).subscribe({
      next: updated => this.notifications.update(list => list.map(n => n.id === updated.id ? updated : n)),
      error: err => this.error.set(errorMessage(err))
    });
  }
}

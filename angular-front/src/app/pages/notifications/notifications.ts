import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { CreditNotification } from '../../models/credit';
import { CreditService } from '../../services/credit.service';

@Component({
  selector: 'app-notifications',
  imports: [DatePipe],
  templateUrl: './notifications.html',
})
export class Notifications {
  private creditService = inject(CreditService);
  protected notifications = signal<CreditNotification[] | null>(null);
  protected error = signal('');

  constructor() {
    this.load();
  }

  protected load() {
    this.error.set('');
    this.creditService.getNotifications().subscribe({
      next: (notifications) => this.notifications.set(notifications),
      error: () => this.error.set('Les notifications sont momentanément indisponibles.'),
    });
  }
}

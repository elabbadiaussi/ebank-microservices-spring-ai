import { DatePipe, DecimalPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Credit, CreditStats, STATUS_CLASSES, STATUS_LABELS } from '../../models/credit';
import { CreditService, Period } from '../../services/credit.service';

@Component({
  selector: 'app-dashboard',
  imports: [FormsModule, DatePipe, DecimalPipe],
  templateUrl: './dashboard.html',
})
export class Dashboard {
  private creditService = inject(CreditService);
  protected readonly labels = STATUS_LABELS;
  protected readonly classes = STATUS_CLASSES;
  protected credits = signal<Credit[]>([]);
  protected stats = signal<CreditStats | null>(null);
  protected selected = signal<Credit | null>(null);
  protected error = signal('');
  protected from = signal('');
  protected to = signal('');
  protected reason = signal('');

  constructor() {
    this.load();
  }

  protected load() {
    const period: Period = { from: this.from(), to: this.to() };
    const onError = () => this.error.set('Impossible de charger les demandes.');
    this.creditService.getAll(period).subscribe({ next: (credits) => this.credits.set(credits), error: onError });
    this.creditService.getStats(period).subscribe({ next: (stats) => this.stats.set(stats), error: onError });
  }

  protected open(credit: Credit) {
    this.error.set('');
    this.reason.set('');
    this.selected.set(credit);
  }

  protected decide(accepted: boolean) {
    this.creditService.decide(this.selected()!.reference, accepted, this.reason().trim()).subscribe({
      next: () => this.refresh(),
      error: (e: HttpErrorResponse) => {
        this.error.set(e.status === 409 ? 'Cette demande est déjà traitée.' : "La décision n'a pas été enregistrée.");
        this.refresh();
      },
    });
  }

  private refresh() {
    this.selected.set(null);
    this.load();
  }

  protected duration(seconds: number | null): string {
    if (seconds === null) {
      return '-';
    }
    if (seconds < 60) {
      return `${Math.round(seconds)} s`;
    }
    const minutes = Math.round(seconds / 60);
    if (minutes < 60) {
      return `${minutes} min`;
    }
    const hours = Math.floor(minutes / 60);
    return hours < 24 ? `${hours} h ${minutes % 60} min` : `${Math.floor(hours / 24)} j ${hours % 24} h`;
  }
}

import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Credit, STATUS_CLASSES, STATUS_LABELS } from '../../models/credit';
import { CreditService } from '../../services/credit.service';

@Component({
  selector: 'app-credits',
  imports: [FormsModule, DatePipe, DecimalPipe],
  templateUrl: './credits.html',
})
export class Credits {
  private creditService = inject(CreditService);
  protected readonly labels = STATUS_LABELS;
  protected readonly classes = STATUS_CLASSES;
  protected credits = signal<Credit[]>([]);
  protected confirming = signal(false);
  protected sending = signal(false);
  protected created = signal('');
  protected error = signal('');
  protected linked = signal(false);
  protected code = signal<{ code: string; expiresAt: string } | null>(null);
  protected amount = signal<number | null>(null);
  protected durationMonths = signal<number | null>(null);

  constructor() {
    this.load();
    this.creditService.isTelegramLinked().subscribe(({ linked }) => this.linked.set(linked));
  }

  protected load() {
    this.creditService.getMine().subscribe({
      next: (credits) => this.credits.set(credits),
      error: () => this.error.set('Impossible de charger vos demandes.'),
    });
  }

  protected submit() {
    this.sending.set(true);
    this.error.set('');
    this.creditService.submit(this.amount()!, this.durationMonths()!).subscribe({
      next: (credit) => {
        this.created.set(credit.reference);
        this.amount.set(null);
        this.durationMonths.set(null);
        this.close();
        this.load();
      },
      error: () => {
        this.error.set("La demande n'a pas été enregistrée. Réessayez plus tard.");
        this.close();
      },
    });
  }

  private close() {
    this.confirming.set(false);
    this.sending.set(false);
  }

  protected createCode() {
    this.creditService.createTelegramCode().subscribe({
      next: (code) => this.code.set(code),
      error: () => this.error.set("Le code n'a pas pu être créé."),
    });
  }
}

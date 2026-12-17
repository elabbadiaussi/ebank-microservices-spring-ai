import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormsModule, NgForm } from '@angular/forms';
import { AccountType, BankAccount, Customer } from '../../models/ebank';
import { EbankService } from '../../services/ebank.service';

@Component({
  selector: 'app-accounts',
  imports: [FormsModule, DatePipe, DecimalPipe],
  templateUrl: './accounts.html',
})
export class Accounts {
  private ebank = inject(EbankService);
  protected accounts = signal<BankAccount[]>([]);
  protected customers = signal<Customer[]>([]);
  protected selected = signal<BankAccount | null>(null);
  protected error = signal('');
  protected readonly labels: Record<AccountType, string> = {
    CURRENT_ACCOUNT: 'Compte courant',
    SAVING_ACCOUNT: 'Compte épargne',
  };
  protected balance: number | null = null;
  protected type: AccountType | null = null;
  protected customerId: number | null = null;

  constructor() {
    this.load();
    this.ebank.getCustomers().subscribe({
      next: (customers) => this.customers.set(customers),
      error: () => this.error.set('Le service des clients est indisponible.'),
    });
  }

  private load() {
    this.ebank.getAccounts().subscribe({
      next: (accounts) => this.accounts.set(accounts),
      error: () => this.error.set('Impossible de charger les comptes.'),
    });
  }

  protected show(id: string) {
    this.ebank.getAccount(id).subscribe({
      next: (account) => this.selected.set(account),
      error: () => this.error.set('Impossible de charger ce compte.'),
    });
  }

  protected add(form: NgForm) {
    this.error.set('');
    this.ebank
      .addAccount({ balance: this.balance!, type: this.type!, customerId: this.customerId! })
      .subscribe({
        next: () => {
          form.resetForm();
          this.load();
        },
        error: () => this.error.set("Le compte n'a pas été créé."),
      });
  }
}

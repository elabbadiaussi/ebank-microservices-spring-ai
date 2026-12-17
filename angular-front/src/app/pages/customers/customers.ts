import { Component, inject, signal } from '@angular/core';
import { FormsModule, NgForm } from '@angular/forms';
import { Customer } from '../../models/ebank';
import { EbankService } from '../../services/ebank.service';

@Component({
  selector: 'app-customers',
  imports: [FormsModule],
  templateUrl: './customers.html',
})
export class Customers {
  private ebank = inject(EbankService);
  protected customers = signal<Customer[]>([]);
  protected error = signal('');
  protected name = '';
  protected email = '';

  constructor() {
    this.load();
  }

  private load() {
    this.ebank.getCustomers().subscribe({
      next: (customers) => this.customers.set(customers),
      error: () => this.error.set('Impossible de charger les clients.'),
    });
  }

  protected add(form: NgForm) {
    this.error.set('');
    this.ebank.addCustomer({ name: this.name, email: this.email }).subscribe({
      next: () => {
        form.resetForm();
        this.load();
      },
      error: () => this.error.set("Le client n'a pas été ajouté. Vérifiez le nom et l'email."),
    });
  }
}

import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { BankAccount, Customer } from '../models/ebank';

export const GATEWAY_URL = 'http://localhost:9999';

@Injectable({ providedIn: 'root' })
export class EbankService {
  private http = inject(HttpClient);

  getCustomers() {
    return this.http.get<Customer[]>(`${GATEWAY_URL}/CUSTOMER-SERVICE/customers`);
  }

  addCustomer(customer: Omit<Customer, 'id'>) {
    return this.http.post<Customer>(`${GATEWAY_URL}/CUSTOMER-SERVICE/customers`, customer);
  }

  getAccounts() {
    return this.http.get<BankAccount[]>(`${GATEWAY_URL}/EBANK-SERVICE/accounts`);
  }

  getAccount(id: string) {
    return this.http.get<BankAccount>(`${GATEWAY_URL}/EBANK-SERVICE/accounts/${id}`);
  }

  addAccount(account: Pick<BankAccount, 'balance' | 'type' | 'customerId'>) {
    return this.http.post<BankAccount>(`${GATEWAY_URL}/EBANK-SERVICE/accounts`, account);
  }
}

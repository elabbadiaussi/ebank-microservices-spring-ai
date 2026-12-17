export interface Customer {
  id: number;
  name: string;
  email: string;
}

export type AccountType = 'CURRENT_ACCOUNT' | 'SAVING_ACCOUNT';

export interface BankAccount {
  id: string;
  createdAt: string;
  balance: number;
  type: AccountType;
  customerId: number;
  customer: Customer | null;
}

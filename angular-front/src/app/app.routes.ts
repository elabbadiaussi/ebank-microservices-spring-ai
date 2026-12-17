import { Routes } from '@angular/router';
import { Accounts } from './pages/accounts/accounts';
import { Chat } from './pages/chat/chat';
import { Customers } from './pages/customers/customers';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'accounts' },
  { path: 'accounts', component: Accounts },
  { path: 'customers', component: Customers },
  { path: 'chat', component: Chat },
];

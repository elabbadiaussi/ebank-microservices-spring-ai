import { inject } from '@angular/core';
import { Routes } from '@angular/router';
import { roleGuard } from './guards/role.guard';
import { Accounts } from './pages/accounts/accounts';
import { Chat } from './pages/chat/chat';
import { Credits } from './pages/credits/credits';
import { Customers } from './pages/customers/customers';
import { Dashboard } from './pages/dashboard/dashboard';
import { Notifications } from './pages/notifications/notifications';
import { AuthService } from './services/auth.service';

export const routes: Routes = [
  {
    path: '',
    pathMatch: 'full',
    redirectTo: () => (inject(AuthService).hasRole('CONSEILLER') ? 'dashboard' : 'credits'),
  },
  { path: 'credits', component: Credits, canActivate: [roleGuard('CLIENT')] },
  { path: 'notifications', component: Notifications, canActivate: [roleGuard('CLIENT')] },
  { path: 'dashboard', component: Dashboard, canActivate: [roleGuard('CONSEILLER')] },
  { path: 'accounts', component: Accounts, canActivate: [roleGuard('CONSEILLER')] },
  { path: 'customers', component: Customers, canActivate: [roleGuard('CONSEILLER')] },
  { path: 'chat', component: Chat, canActivate: [roleGuard('CONSEILLER')] },
];

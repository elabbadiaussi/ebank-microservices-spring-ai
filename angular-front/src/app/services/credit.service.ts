import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Credit, CreditNotification, CreditStats } from '../models/credit';
import { GATEWAY_URL } from './ebank.service';

const CREDIT_URL = `${GATEWAY_URL}/CREDIT-SERVICE`;

/** Dates au format AAAA-MM-JJ, vides si la période n'est pas limitée. */
export interface Period {
  from: string;
  to: string;
}

@Injectable({ providedIn: 'root' })
export class CreditService {
  private http = inject(HttpClient);

  submit(amount: number, durationMonths: number) {
    return this.http.post<Credit>(`${CREDIT_URL}/credits`, { amount, durationMonths });
  }

  getMine() {
    return this.http.get<Credit[]>(`${CREDIT_URL}/credits/mine`);
  }

  getAll(period: Period) {
    return this.http.get<Credit[]>(`${CREDIT_URL}/credits`, { params: this.params(period) });
  }

  getStats(period: Period) {
    return this.http.get<CreditStats>(`${CREDIT_URL}/credits/stats`, { params: this.params(period) });
  }

  decide(reference: string, accepted: boolean, reason: string) {
    return this.http.put<Credit>(`${CREDIT_URL}/credits/${reference}/decision`, { accepted, reason });
  }

  isTelegramLinked() {
    return this.http.get<{ linked: boolean }>(`${CREDIT_URL}/telegram-link`);
  }

  createTelegramCode() {
    return this.http.post<{ code: string; expiresAt: string }>(`${CREDIT_URL}/telegram-link/code`, null);
  }

  getNotifications() {
    return this.http.get<CreditNotification[]>(`${GATEWAY_URL}/NOTIFICATION-SERVICE/notifications`);
  }

  private params(period: Period) {
    return Object.fromEntries(Object.entries(period).filter(([, value]) => value));
  }
}

import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { GATEWAY_URL } from './ebank.service';

@Injectable({ providedIn: 'root' })
export class ChatService {
  private conversationId = `web-${crypto.randomUUID()}`;

  /** Émet chaque morceau de la réponse dès que l'agent l'envoie. */
  ask(query: string): Observable<string> {
    return new Observable((subscriber) => {
      const params = new URLSearchParams({ query, conversationId: this.conversationId });
      const source = new EventSource(`${GATEWAY_URL}/EBANK-BOT/chat/stream?${params}`);
      const text = (event: Event) => JSON.parse((event as MessageEvent).data).text as string;

      source.onmessage = (event) => subscriber.next(text(event));
      source.addEventListener('failure', (event) => subscriber.error(new Error(text(event))));
      source.addEventListener('done', () => subscriber.complete());
      source.onerror = () => subscriber.error(new Error('Le chatbot ne répond pas.'));
      return () => source.close();
    });
  }
}

import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { AuthService } from './auth.service';
import { GATEWAY_URL } from './ebank.service';

@Injectable({ providedIn: 'root' })
export class ChatService {
  private auth = inject(AuthService);
  private conversationId = `web-${crypto.randomUUID()}`;

  /** Émet chaque morceau de la réponse dès que l'agent l'envoie. */
  ask(query: string): Observable<string> {
    return new Observable((subscriber) => {
      const abort = new AbortController();
      this.read(query, abort.signal, (text) => subscriber.next(text)).then(
        () => subscriber.complete(),
        (error) => subscriber.error(error),
      );
      return () => abort.abort();
    });
  }

  /** fetch plutôt qu'EventSource, qui ne permet pas d'envoyer le jeton dans un en-tête. */
  private async read(query: string, signal: AbortSignal, onText: (text: string) => void) {
    const params = new URLSearchParams({ query, conversationId: this.conversationId });
    const response = await fetch(`${GATEWAY_URL}/EBANK-BOT/chat/stream?${params}`, {
      headers: { Authorization: `Bearer ${await this.auth.getToken()}` },
      signal,
    }).catch(() => null);
    if (!response?.ok || !response.body) {
      throw new Error('Le chatbot ne répond pas.');
    }
    const reader = response.body.pipeThrough(new TextDecoderStream()).getReader();
    let buffer = '';
    while (true) {
      const { done, value } = await reader.read();
      if (done) {
        throw new Error('La réponse a été interrompue.');
      }
      buffer += value;
      const events = buffer.split('\n\n');
      buffer = events.pop()!;
      for (const event of events) {
        const name = /^event:(.*)$/m.exec(event)?.[1].trim();
        const text = JSON.parse(/^data:(.*)$/m.exec(event)![1]).text as string;
        if (name === 'done') {
          return;
        }
        if (name === 'failure') {
          throw new Error(text);
        }
        onText(text);
      }
    }
  }
}

import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MarkdownComponent } from 'ngx-markdown';
import { ChatService } from '../../services/chat.service';

interface Message {
  from: 'user' | 'bot' | 'error';
  text: string;
}

@Component({
  selector: 'app-chat',
  imports: [FormsModule, MarkdownComponent],
  templateUrl: './chat.html',
})
export class Chat {
  private chat = inject(ChatService);
  protected messages = signal<Message[]>([]);
  protected answering = signal(false);
  protected query = signal('');

  protected send() {
    const query = this.query().trim();
    if (!query || this.answering()) {
      return;
    }
    this.query.set('');
    this.answering.set(true);
    this.messages.update((m) => [...m, { from: 'user', text: query }, { from: 'bot', text: '' }]);
    this.chat.ask(query).subscribe({
      next: (part) => this.updateLast((last) => ({ ...last, text: last.text + part })),
      error: (e: Error) => {
        this.updateLast(() => ({ from: 'error', text: e.message }));
        this.answering.set(false);
      },
      complete: () => this.answering.set(false),
    });
  }

  private updateLast(change: (last: Message) => Message) {
    this.messages.update((m) => [...m.slice(0, -1), change(m[m.length - 1])]);
  }
}

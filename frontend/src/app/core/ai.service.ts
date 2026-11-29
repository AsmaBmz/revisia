import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { AuthService } from './auth.service';

/**
 * Explication en streaming (Server-Sent Events) envoyée par ai-service.
 * On utilise fetch() plutôt qu'EventSource car il faut un POST avec l'en-tête Authorization.
 * Chaque événement "data: {"t": "mot "}" est émis dans l'Observable dès sa réception.
 */
@Injectable({ providedIn: 'root' })
export class AiService {
  private auth = inject(AuthService);

  explain(attemptId: number, questionId: number): Observable<string> {
    return new Observable<string>((subscriber) => {
      const controller = new AbortController();

      fetch('/api/ai/explain', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          Accept: 'text/event-stream',
          Authorization: `Bearer ${this.auth.token}`,
        },
        body: JSON.stringify({ attemptId, questionId }),
        signal: controller.signal,
      })
        .then(async (response) => {
          if (!response.ok || !response.body) throw new Error(`Erreur ${response.status}`);
          const reader = response.body.getReader();
          const decoder = new TextDecoder();
          let buffer = '';
          while (true) {
            const { value, done } = await reader.read();
            if (done) break;
            buffer += decoder.decode(value, { stream: true });
            // Les événements SSE sont séparés par une ligne vide
            const events = buffer.split(/\r?\n\r?\n/);
            buffer = events.pop() ?? '';
            for (const event of events) {
              const isError = /^event:\s*error/m.test(event);
              for (const line of event.split(/\r?\n/)) {
                if (!line.startsWith('data:')) continue;
                const token = JSON.parse(line.slice(5)).t as string;
                if (isError) throw new Error(token);
                if (token) subscriber.next(token);
              }
            }
          }
          subscriber.complete();
        })
        .catch((err) => {
          if (err.name !== 'AbortError') subscriber.error(err);
        });

      return () => controller.abort();
    });
  }
}

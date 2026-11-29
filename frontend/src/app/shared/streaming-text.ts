import { Component, input } from '@angular/core';
import { MatIconModule } from '@angular/material/icon';

/** Bulle d'explication de l'IA : le texte grandit mot après mot, avec un curseur clignotant. */
@Component({
  selector: 'app-streaming-text',
  imports: [MatIconModule],
  template: `
    <div class="ai-bubble" aria-live="polite">
      <div class="ai-head">
        <mat-icon>auto_awesome</mat-icon>
        <span>Explication de l'IA</span>
      </div>
      <p>
        {{ text() }}
        @if (streaming()) {
          <span class="cursor">▍</span>
        }
      </p>
    </div>
  `,
  styles: `
    .ai-bubble { margin-top: 12px; padding: 14px 16px; border-radius: 14px;
      background: #f0fdff; color: #134e4a; border: 1px solid #a5f3fc; border-left: 4px solid #06b6d4; }
    .ai-head { display: flex; align-items: center; gap: 6px; font-weight: 600; font-size: 13px; margin-bottom: 6px; }
    .ai-head mat-icon { font-size: 18px; width: 18px; height: 18px; }
    p { margin: 0; line-height: 1.6; white-space: pre-wrap; }
    .cursor { animation: blink 1s steps(1) infinite; }
    @keyframes blink { 50% { opacity: 0; } }
  `,
})
export class StreamingText {
  text = input('');
  streaming = input(false);
}

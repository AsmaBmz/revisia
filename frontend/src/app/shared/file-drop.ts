import { Component, input, output, signal } from '@angular/core';
import { MatIconModule } from '@angular/material/icon';
import { MatButtonModule } from '@angular/material/button';

/**
 * Zone de dépôt de fichier (glisser-déposer ou clic).
 * Affiche un aperçu quand le fichier est une image.
 */
@Component({
  selector: 'app-file-drop',
  imports: [MatIconModule, MatButtonModule],
  template: `
    <div
      class="drop-zone"
      [class.dragging]="dragging()"
      [class.filled]="file()"
      (click)="picker.click()"
      (dragover)="$event.preventDefault(); dragging.set(true)"
      (dragleave)="dragging.set(false)"
      (drop)="onDrop($event)"
    >
      <input #picker type="file" hidden [accept]="accept()" (change)="onPick($event)" />
      @if (preview()) {
        <img class="drop-preview" [src]="preview()" alt="Aperçu de l'image" />
      } @else {
        <mat-icon class="drop-icon">{{ file() ? 'task' : icon() }}</mat-icon>
      }
      @if (file(); as f) {
        <strong>{{ f.name }}</strong>
        <span class="muted small">{{ (f.size / 1024 / 1024).toFixed(2) }} Mo · cliquez pour changer</span>
      } @else {
        <strong>{{ label() }}</strong>
        <span class="muted small">{{ hint() }}</span>
      }
    </div>
    @if (error()) {
      <p class="error small">{{ error() }}</p>
    }
  `,
})
export class FileDrop {
  label = input('Déposez un fichier ici');
  hint = input('ou cliquez pour parcourir');
  accept = input('*/*');
  icon = input('upload_file');
  maxMb = input(20);
  fileChange = output<File | null>();

  file = signal<File | null>(null);
  preview = signal<string | null>(null);
  dragging = signal(false);
  error = signal<string | null>(null);

  onDrop(event: DragEvent) {
    event.preventDefault();
    this.dragging.set(false);
    const f = event.dataTransfer?.files?.[0];
    if (f) this.select(f);
  }

  onPick(event: Event) {
    const f = (event.target as HTMLInputElement).files?.[0];
    if (f) this.select(f);
  }

  private select(f: File) {
    const accepted = this.accept().split(',').map((a) => a.trim());
    const ok = accepted.some((a) => a === '*/*' || (a.endsWith('/*') ? f.type.startsWith(a.slice(0, -1)) : f.type === a));
    if (!ok) {
      this.error.set('Format de fichier non accepté');
      return;
    }
    if (f.size > this.maxMb() * 1024 * 1024) {
      this.error.set(`Fichier trop volumineux (max ${this.maxMb()} Mo)`);
      return;
    }
    this.error.set(null);
    this.file.set(f);
    if (this.preview()) URL.revokeObjectURL(this.preview()!);
    this.preview.set(f.type.startsWith('image/') ? URL.createObjectURL(f) : null);
    this.fileChange.emit(f);
  }
}

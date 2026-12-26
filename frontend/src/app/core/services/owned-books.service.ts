import { effect, inject, Injectable, signal } from '@angular/core';
import { AuthStateService } from './auth-state.service';
import { CustomerLibraryApiService } from './customer-library-api.service';

@Injectable({ providedIn: 'root' })
export class OwnedBooksService {
  private readonly authState = inject(AuthStateService);
  private readonly libraryApi = inject(CustomerLibraryApiService);
  private loadedUserId: number | null = null;

  readonly ids = signal<Set<number>>(new Set());
  readonly loading = signal(false);
  readonly ready = signal(false);
  readonly error = signal('');

  constructor() {
    effect(() => {
      const user = this.authState.currentUser();
      if (user?.role === 'CUSTOMER') {
        if (this.loadedUserId !== user.id) this.load(user.id);
        return;
      }

      this.loadedUserId = null;
      this.ids.set(new Set());
      this.loading.set(false);
      this.ready.set(true);
      this.error.set('');
    });
  }

  isPurchased(ebookId: number): boolean {
    return this.ids().has(ebookId);
  }

  retry(): void {
    const user = this.authState.currentUser();
    if (user?.role === 'CUSTOMER') this.load(user.id);
  }

  private load(userId: number): void {
    this.loadedUserId = userId;
    this.loading.set(true);
    this.ready.set(false);
    this.error.set('');
    this.libraryApi.getPurchasedEbookIds().subscribe({
      next: (response) => {
        if (this.authState.currentUser()?.id !== userId) return;
        if (!response.success || !response.data) {
          this.loadedUserId = null;
          this.error.set(response.message || 'Could not check your library. Please retry.');
          this.loading.set(false);
          return;
        }
        this.ids.set(new Set(response.data));
        this.loading.set(false);
        this.ready.set(true);
      },
      error: () => {
        this.loadedUserId = null;
        this.error.set('Could not check your library. Please retry.');
        this.loading.set(false);
      },
    });
  }
}

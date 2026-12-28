import { computed, effect, inject, Injectable, PLATFORM_ID, signal } from '@angular/core';
import { isPlatformBrowser } from '@angular/common';

import { Ebook } from '../models/ebook.model';
import { CartItem } from '../models/cart-item.model';
import { AuthStateService } from './auth-state.service';
import { OwnedBooksService } from './owned-books.service';
import { CustomerCartApiService } from './customer-cart-api.service';

@Injectable({
  providedIn: 'root',
})
export class CartService {
  private readonly platformId = inject(PLATFORM_ID);
  private readonly authState = inject(AuthStateService);
  private readonly ownedBooks = inject(OwnedBooksService);
  private readonly serverCart = inject(CustomerCartApiService);
  private readonly storageKey = 'ebook-marketplace-cart-v1';
  private syncedUserId: number | null = null;

  readonly items = signal<CartItem[]>(this.loadCart());

  constructor() {
    if (isPlatformBrowser(this.platformId)) {
      window.addEventListener('storage', (event) => {
        if (event.key !== this.storageKey || !event.newValue) return;
        const otherTabItems = this.parseCart(event.newValue);
        this.items.set(otherTabItems);
        const user = this.authState.currentUser();
        if (user?.role === 'CUSTOMER') this.mergeServerCart(otherTabItems);
      });
    }

    effect(() => {
      const user = this.authState.currentUser();
      if (user?.role !== 'CUSTOMER') {
        this.syncedUserId = null;
        return;
      }
      if (this.syncedUserId === user.id) return;
      this.syncedUserId = user.id;
      this.mergeServerCart(this.items());
    });

    effect(() => {
      if (this.authState.currentUser()?.role !== 'CUSTOMER' || !this.ownedBooks.ready()) return;
      const ownedIds = this.ownedBooks.ids();
      this.items.update((items) => {
        const eligible = items.filter(
          (item) => item.productType !== 'DIGITAL' || !ownedIds.has(item.productId),
        );
        if (eligible.length !== items.length) {
          this.persistCart(eligible);
          const removed = items.filter((item) => !eligible.includes(item));
          removed.forEach((item) => this.serverCart.remove(item).subscribe());
          return eligible;
        }
        return items;
      });
    });
  }

  readonly itemCount = computed(() =>
    this.items().reduce((total, item) => total + item.quantity, 0),
  );

  readonly uniqueItemCount = computed(() => this.items().length);

  readonly subtotal = computed(() =>
    this.items().reduce((total, item) => total + item.unitPrice * item.quantity, 0),
  );

  readonly currency = computed(() => this.items()[0]?.currency ?? 'INR');

  addEbook(ebook: Ebook): boolean {
    if (
      (this.authState.currentUser()?.role === 'CUSTOMER' && !this.ownedBooks.ready()) ||
      this.ownedBooks.isPurchased(ebook.id)
    ) {
      return false;
    }

    if (
      this.items().some((item) => item.productType === 'DIGITAL' && item.productId === ebook.id)
    ) {
      return false;
    }

    const item: CartItem = {
      productId: ebook.id,
      productType: 'DIGITAL',
      title: ebook.title,
      slug: ebook.slug,
      unitPrice: ebook.price,
      currency: ebook.currency,
      quantity: 1,
    };

    this.items.update((current) => [...current, item]);
    this.persistCart();
    this.mergeServerCart(this.items());

    return true;
  }

  addPhysicalBook(book: Omit<CartItem, 'productType' | 'quantity'>): void {
    const existing = this.items().find(
      (item) => item.productType === 'PHYSICAL' && item.productId === book.productId,
    );

    if (existing) {
      this.updateQuantity('PHYSICAL', book.productId, existing.quantity + 1);
      return;
    }

    const item: CartItem = {
      ...book,
      productType: 'PHYSICAL',
      quantity: 1,
    };

    this.items.update((current) => [...current, item]);
    this.persistCart();
    this.mergeServerCart(this.items());
  }

  updateQuantity(productType: CartItem['productType'], productId: number, quantity: number): void {
    if (!Number.isInteger(quantity) || quantity < 1) {
      return;
    }

    this.items.update((current) =>
      current.map((item) => {
        if (item.productType !== productType || item.productId !== productId) {
          return item;
        }

        return {
          ...item,
          quantity: item.productType === 'DIGITAL' ? 1 : quantity,
        };
      }),
    );

    this.persistCart();
    const item = this.items().find((candidate) => candidate.productType === productType && candidate.productId === productId);
    if (item && this.authState.currentUser()?.role === 'CUSTOMER') {
      this.serverCart.set(item).subscribe({ next: (cart) => this.applyServerCart(cart.items), error: () => undefined });
    }
  }

  removeItem(productType: CartItem['productType'], productId: number): void {
    const removed = this.items().find((item) => item.productType === productType && item.productId === productId);
    this.items.update((current) =>
      current.filter((item) => item.productType !== productType || item.productId !== productId),
    );

    this.persistCart();
    if (removed && this.authState.currentUser()?.role === 'CUSTOMER') {
      this.serverCart.remove(removed).subscribe({ next: (cart) => this.applyServerCart(cart.items), error: () => undefined });
    }
  }

  clear(): void {
    this.items.set([]);
    this.persistCart();
    if (this.authState.currentUser()?.role === 'CUSTOMER') this.serverCart.clear().subscribe({ error: () => undefined });
  }

  isInCart(productId: number, productType: CartItem['productType'] = 'DIGITAL'): boolean {
    return this.items().some(
      (item) => item.productId === productId && item.productType === productType,
    );
  }

  private loadCart(): CartItem[] {
    if (!isPlatformBrowser(this.platformId)) {
      return [];
    }

    try {
      const storedCart = localStorage.getItem(this.storageKey);

      if (!storedCart) {
        return [];
      }

      return this.parseCart(storedCart);
    } catch {
      return [];
    }
  }

  private parseCart(value: string): CartItem[] {
    try {
      const parsed: unknown = JSON.parse(value);
      if (!Array.isArray(parsed)) return [];
      return parsed.filter(
        (item): item is CartItem =>
          item !== null &&
          typeof item === 'object' &&
          Number.isInteger(item.productId) &&
          item.productId > 0 &&
          (item.productType === 'DIGITAL' || item.productType === 'PHYSICAL') &&
          typeof item.title === 'string' &&
          typeof item.slug === 'string' &&
          typeof item.unitPrice === 'number' &&
          Number.isFinite(item.unitPrice) &&
          item.unitPrice >= 0 &&
          typeof item.currency === 'string' &&
          Number.isInteger(item.quantity) &&
          item.quantity >= 1 &&
          (item.productType !== 'DIGITAL' || item.quantity === 1),
      );
    } catch {
      return [];
    }
  }

  private mergeServerCart(items: CartItem[]): void {
    if (this.authState.currentUser()?.role !== 'CUSTOMER') return;
    this.serverCart.merge(items).subscribe({ next: (cart) => this.applyServerCart(cart.items), error: () => undefined });
  }

  private applyServerCart(items: CartItem[]): void {
    this.items.set(items);
    this.persistCart(items);
  }

  private persistCart(items = this.items()): void {
    if (!isPlatformBrowser(this.platformId)) {
      return;
    }

    try {
      localStorage.setItem(this.storageKey, JSON.stringify(items));
    } catch (error) {
      console.error('Unable to persist shopping cart:', error);
    }
  }
}

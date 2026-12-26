import { Component, DestroyRef, computed, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize } from 'rxjs';

import { AuthStateService } from '../../core/services/auth-state.service';
import { CartService } from '../../core/services/cart.service';
import { CustomerOrderApiService, RazorpayOrderResponse } from '../../core/services/customer-order-api.service';
import { CustomerPaymentApiService } from '../../core/services/customer-payment-api.service';
import { OwnedBooksService } from '../../core/services/owned-books.service';
import { CreateOrderResponse } from '../../core/models/customer-order.model';
import { StoreHeaderComponent } from '../../shared/components/store-header/store-header.component';

interface RazorpaySuccess {
  razorpay_payment_id: string;
  razorpay_order_id: string;
  razorpay_signature: string;
}

interface RazorpayOptions {
  key: string;
  amount: number;
  currency: string;
  name: string;
  description: string;
  order_id: string;
  theme: { color: string };
  handler: (response: RazorpaySuccess) => void;
  modal: { ondismiss: () => void };
}

interface RazorpayInstance {
  open(): void;
  on(event: 'payment.failed', handler: (response: { error?: { description?: string } }) => void): void;
}

declare global {
  interface Window {
    Razorpay?: new (options: RazorpayOptions) => RazorpayInstance;
  }
}

@Component({
  selector: 'app-checkout',
  standalone: true,
  imports: [RouterLink, StoreHeaderComponent],
  templateUrl: './checkout.component.html',
  styleUrl: './checkout.component.scss',
})
export class CheckoutComponent {
  readonly cart = inject(CartService);
  private readonly orderApi = inject(CustomerOrderApiService);
  private readonly paymentApi = inject(CustomerPaymentApiService);
  readonly ownedBooks = inject(OwnedBooksService);
  private readonly authState = inject(AuthStateService);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);

  readonly submitting = signal(false);
  readonly verifying = signal(false);
  readonly error = signal('');
  readonly paymentChoice = signal<'RAZORPAY' | 'UPI_MANUAL'>('RAZORPAY');
  readonly pendingOrder = signal<CreateOrderResponse | null>(null);
  readonly pendingRazorpayOrder = signal<RazorpayOrderResponse | null>(null);
  readonly pendingPaymentVerification = signal<RazorpaySuccess | null>(null);
  readonly containsPhysical = computed(() => this.cart.items().some((item) => item.productType !== 'DIGITAL'));

  formatPrice(price: number, currency: string): string {
    return new Intl.NumberFormat('en-IN', {
      style: 'currency',
      currency,
      maximumFractionDigits: 2,
    }).format(price);
  }

  placeOrder(): void {
    if (this.submitting() || this.verifying()) return;
    this.error.set('');

    if (!this.cart.items().length) {
      this.error.set('Your cart is empty. Browse the shelves to choose a book.');
      return;
    }
    if (!this.ownedBooks.ready()) {
      this.error.set(this.ownedBooks.error() || 'Checking your library before checkout. Please wait.');
      return;
    }
    const alreadyOwned = this.cart.items().find(
      (item) => item.productType === 'DIGITAL' && this.ownedBooks.isPurchased(item.productId),
    );
    if (alreadyOwned) {
      this.cart.removeItem(alreadyOwned.productType, alreadyOwned.productId);
      this.error.set(`${alreadyOwned.title} is already in your library and was removed from the cart.`);
      return;
    }
    if (!this.authState.isAuthenticated()) {
      this.router.navigate(['/login'], { queryParams: { returnUrl: '/checkout' } });
      return;
    }
    if (this.containsPhysical()) {
      this.error.set('Print editions cannot be checked out yet. Remove them from your cart to continue.');
      return;
    }

    const existingOrder = this.pendingOrder();
    if (existingOrder) {
      if (this.paymentChoice() === 'UPI_MANUAL') {
        this.cart.clear();
        this.router.navigate(['/account/orders']);
        return;
      }
      const pendingVerification = this.pendingPaymentVerification();
      if (pendingVerification) {
        this.verifyPayment(existingOrder, pendingVerification);
        return;
      }
      this.startRazorpay(existingOrder);
      return;
    }

    const ebookIds = this.cart.items().map((item) => item.productId);
    if (
      ebookIds.length > 20 ||
      ebookIds.some((id) => !Number.isInteger(id) || id <= 0) ||
      new Set(ebookIds).size !== ebookIds.length ||
      this.cart.items().some((item) => item.quantity !== 1)
    ) {
      this.error.set('Your cart needs a quick review. Return to your cart and try again.');
      return;
    }

    this.submitting.set(true);
    this.orderApi
      .createOrder(ebookIds)
      .pipe(finalize(() => this.submitting.set(false)), takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (response) => {
          if (!response.success || !response.data) {
            this.error.set(response.message || 'We couldn’t create your order. Please try again.');
            return;
          }
          if (this.paymentChoice() === 'UPI_MANUAL') {
            this.cart.clear();
            this.router.navigate(['/account/orders']);
            return;
          }
          this.pendingOrder.set(response.data);
          this.startRazorpay(response.data);
        },
        error: (httpError) => {
          this.error.set(httpError.error?.message || 'We couldn’t create your order. Please review your cart and try again.');
        },
      });
  }

  private startRazorpay(order: CreateOrderResponse): void {
    this.submitting.set(true);
    this.orderApi
      .createRazorpayOrder(order.orderId, order.payment.paymentId)
      .pipe(finalize(() => this.submitting.set(false)), takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (response) => {
          if (!response.success || !response.data) {
            this.error.set(response.message || 'Razorpay checkout is unavailable. You can retry or use manual UPI.');
            return;
          }
          this.pendingRazorpayOrder.set(response.data);
          this.openRazorpay(order, response.data);
        },
        error: (httpError) => {
          this.error.set(httpError.error?.message || 'Razorpay checkout is unavailable. Check test credentials or choose manual UPI.');
        },
      });
  }

  private async openRazorpay(order: CreateOrderResponse, providerOrder: RazorpayOrderResponse): Promise<void> {
    try {
      await this.loadRazorpayScript();
      if (!window.Razorpay) throw new Error('Razorpay Checkout did not load. Please retry.');

      const checkout = new window.Razorpay({
        key: providerOrder.keyId,
        amount: providerOrder.amount,
        currency: providerOrder.currency,
        name: 'Reading Room',
        description: `Digital book order ${order.orderId}`,
        order_id: providerOrder.providerOrderId,
        theme: { color: '#30283a' },
        handler: (result) => this.verifyPayment(order, result),
        modal: { ondismiss: () => this.error.set('Checkout closed. Your order is saved and ready to retry.') },
      });
      checkout.on('payment.failed', (result) => {
        this.error.set(result.error?.description || 'Payment did not complete. You can retry checkout.');
      });
      checkout.open();
    } catch (error) {
      this.error.set(error instanceof Error ? error.message : 'Razorpay Checkout did not load. Please retry.');
    }
  }

  private verifyPayment(order: CreateOrderResponse, result: RazorpaySuccess): void {
    this.pendingPaymentVerification.set(result);
    this.verifying.set(true);
    this.error.set('');
    this.paymentApi
      .verifyRazorpayPayment(order.orderId, order.payment.paymentId, {
        razorpayPaymentId: result.razorpay_payment_id,
        razorpayOrderId: result.razorpay_order_id,
        razorpaySignature: result.razorpay_signature,
      })
      .pipe(finalize(() => this.verifying.set(false)), takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (response) => {
          if (!response.success || !response.data || response.data.status !== 'VERIFIED') {
            this.error.set(response.message || 'Payment is still being confirmed. Please retry verification.');
            return;
          }
          this.pendingPaymentVerification.set(null);
          this.cart.clear();
          this.router.navigate(['/account/orders']);
        },
        error: (httpError) => {
          this.error.set(httpError.error?.message || 'Payment was received, but confirmation could not be completed. Retry checkout verification or check My Orders.');
        },
      });
  }

  private loadRazorpayScript(): Promise<void> {
    if (window.Razorpay) return Promise.resolve();
    const existing = document.querySelector<HTMLScriptElement>('script[data-razorpay-checkout]');
    if (existing) {
      return new Promise((resolve, reject) => {
        existing.addEventListener('load', () => resolve(), { once: true });
        existing.addEventListener('error', () => reject(new Error('Razorpay Checkout could not be loaded.')), { once: true });
      });
    }
    return new Promise((resolve, reject) => {
      const script = document.createElement('script');
      script.src = 'https://checkout.razorpay.com/v1/checkout.js';
      script.async = true;
      script.dataset['razorpayCheckout'] = 'true';
      script.onload = () => resolve();
      script.onerror = () => reject(new Error('Razorpay Checkout could not be loaded.'));
      document.head.appendChild(script);
    });
  }
}

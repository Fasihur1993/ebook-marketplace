import { Component, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';

import { CartService } from '../../core/services/cart.service';
import { CartItem } from '../../core/models/cart-item.model';
import { StoreHeaderComponent } from '../../shared/components/store-header/store-header.component';

@Component({
  selector: 'app-cart',
  standalone: true,
  imports: [RouterLink, StoreHeaderComponent],
  templateUrl: './cart.component.html',
  styleUrl: './cart.component.scss',
})
export class CartComponent {
  readonly cart = inject(CartService);

  private readonly router = inject(Router);
  readonly checkoutError = signal('');

  formatPrice(price: number, currency: string): string {
    return new Intl.NumberFormat('en-IN', {
      style: 'currency',
      currency,
      maximumFractionDigits: 2,
    }).format(price);
  }

  increaseQuantity(item: CartItem): void {
    if (item.productType === 'PHYSICAL') {
      this.cart.updateQuantity(item.productType, item.productId, item.quantity + 1);
    }
  }

  decreaseQuantity(item: CartItem): void {
    if (item.productType === 'PHYSICAL' && item.quantity > 1) {
      this.cart.updateQuantity(item.productType, item.productId, item.quantity - 1);
    }
  }

  removeItem(item: CartItem): void {
    this.cart.removeItem(item.productType, item.productId);
    this.checkoutError.set('');
  }

  checkout(): void {
    this.checkoutError.set('');
    this.router.navigate(['/checkout']);
  }
}

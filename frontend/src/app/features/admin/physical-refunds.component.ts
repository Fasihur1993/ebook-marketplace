import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { AdminRefund, PhysicalBookApiService } from '../../core/services/physical-book-api.service';

@Component({
  selector: 'app-physical-refunds',
  standalone: true,
  imports: [CurrencyPipe, DatePipe],
  template: `
    <main class="refunds">
      <p class="eyebrow">OPERATIONS</p>
      <h1>Physical order refunds</h1>
      <p class="intro">Confirm completed refunds after a physical item cancellation.</p>
      @if (error()) { <p class="error" role="alert">{{ error() }}</p> }
      @if (loading()) { <p role="status">Loading refunds…</p> }
      @else if (!refunds().length) { <p class="empty">No refunds are waiting for confirmation.</p> }
      @for (refund of refunds(); track refund.id) {
        <article>
          <div>
            <h2>{{ refund.itemTitle }}</h2>
            <p>Order #{{ refund.orderId }} · {{ refund.amount | currency:'INR':'symbol-narrow':'1.2-2':'en-IN' }} · {{ refund.createdAt | date:'dd MMM yyyy' }}</p>
            <p>{{ refund.paymentMethod === 'RAZORPAY' ? 'Razorpay' : 'Manual UPI' }} · {{ refund.status }}</p>
            @if (refund.providerRefundId) { <p>Razorpay refund: {{ refund.providerRefundId }}</p> }
          </div>
          <button type="button" (click)="confirm(refund)">Confirm refund</button>
        </article>
      }
    </main>
  `,
  styles: [`
    .refunds{max-width:850px;margin:auto;color:#25251f}.eyebrow{font-size:11px;letter-spacing:.16em;color:#8c6d3f}
    h1{font:40px Georgia,serif;margin:8px 0}.intro,article p{color:#777;font-size:13px}
    article,.empty{display:flex;justify-content:space-between;align-items:center;gap:16px;margin:14px 0;padding:18px;border:1px solid #e7e2d9;background:#fff}
    h2{font:21px Georgia,serif;margin:0}button{padding:10px 14px;border:0;background:#252923;color:white;cursor:pointer}.error{color:#a33}
    @media(max-width:550px){h1{font-size:32px}article{align-items:flex-start;flex-direction:column}}
  `],
})
export class PhysicalRefundsComponent implements OnInit {
  private readonly api = inject(PhysicalBookApiService);
  readonly refunds = signal<AdminRefund[]>([]);
  readonly loading = signal(true);
  readonly error = signal('');

  ngOnInit(): void { this.load(); }
  load(): void {
    this.loading.set(true);
    this.api.pendingRefunds().subscribe({
      next: (response) => { this.refunds.set(response.data ?? []); this.loading.set(false); },
      error: () => { this.error.set('Refunds could not load.'); this.loading.set(false); },
    });
  }
  confirm(refund: AdminRefund): void {
    let providerRefundId = refund.providerRefundId || '';
    if (refund.paymentMethod === 'RAZORPAY' && !providerRefundId) {
      providerRefundId = window.prompt('Razorpay refund ID') || '';
      if (!providerRefundId) return;
    }
    this.api.confirmRefund(refund.id, providerRefundId).subscribe({
      next: () => this.load(),
      error: (error) => this.error.set(error.error?.message || 'Refund could not be confirmed.'),
    });
  }
}

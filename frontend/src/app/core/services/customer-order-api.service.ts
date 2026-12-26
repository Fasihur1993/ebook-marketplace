import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';

import { API_BASE_URL } from '../config/api.config';
import { ApiResponse } from '../models/api-response.model';
import { CreateOrderResponse, CustomerOrder, SpringPage } from '../models/customer-order.model';

export interface RazorpayOrderResponse {
  paymentId: number;
  keyId: string;
  providerOrderId: string;
  amount: number;
  currency: string;
  mode: 'test' | 'live';
}

@Injectable({
  providedIn: 'root',
})
export class CustomerOrderApiService {
  private readonly http = inject(HttpClient);

  private readonly apiUrl = `${API_BASE_URL}/me/orders`;
  private readonly ordersApiUrl = `${API_BASE_URL}/orders`;

  getOrders(
    page: number = 0,
    size: number = 20,
  ): Observable<ApiResponse<SpringPage<CustomerOrder>>> {
    const params = new HttpParams().set('page', page).set('size', size);

    return this.http.get<ApiResponse<SpringPage<CustomerOrder>>>(this.apiUrl, { params });
  }

  createOrder(ebookIds: number[]): Observable<ApiResponse<CreateOrderResponse>> {
    return this.http.post<ApiResponse<CreateOrderResponse>>(this.ordersApiUrl, { ebookIds });
  }

  createRazorpayOrder(orderId: number, paymentId: number): Observable<ApiResponse<RazorpayOrderResponse>> {
    return this.http.post<ApiResponse<RazorpayOrderResponse>>(
      `${this.ordersApiUrl}/${orderId}/payments/${paymentId}/razorpay/order`,
      null,
    );
  }
}

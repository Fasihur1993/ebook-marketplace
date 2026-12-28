import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../config/api.config';
import { ApiResponse } from '../models/api-response.model';
import { PhysicalBook, PhysicalBookRequest } from '../models/physical-book.model';
import { CustomerOrderItem } from '../models/customer-order.model';

export interface SpringPage<T> { content: T[]; number: number; totalPages: number; totalElements: number; size: number; }
export interface AdminPhysicalOrder { orderId: number; customerName: string; customerEmail: string; createdAt: string; shippingAddressSnapshot: Record<string,string>; items: CustomerOrderItem[]; }
export interface AdminRefund { id:number; orderId:number; orderItemId:number; itemTitle:string; amount:number; status:string; paymentMethod:'RAZORPAY'|'UPI_MANUAL'; providerRefundId:string|null; createdAt:string; }

@Injectable({ providedIn: 'root' })
export class PhysicalBookApiService {
  private readonly http = inject(HttpClient);
  private readonly publicUrl = `${API_BASE_URL}/physical-books`;
  private readonly adminUrl = `${API_BASE_URL}/admin/physical-books`;
  list(page = 0, size = 12, search = ''): Observable<ApiResponse<SpringPage<PhysicalBook>>> {
    let params = new HttpParams().set('page', page).set('size', size);
    if (search.trim()) params = params.set('search', search.trim());
    return this.http.get<ApiResponse<SpringPage<PhysicalBook>>>(this.publicUrl, { params });
  }
  get(slug: string): Observable<ApiResponse<PhysicalBook>> { return this.http.get<ApiResponse<PhysicalBook>>(`${this.publicUrl}/${encodeURIComponent(slug)}`); }
  adminList(): Observable<SpringPage<PhysicalBook>> { return this.http.get<SpringPage<PhysicalBook>>(this.adminUrl); }
  adminGet(id: number): Observable<PhysicalBook> { return this.http.get<PhysicalBook>(`${this.adminUrl}/${id}`); }
  create(request: PhysicalBookRequest): Observable<PhysicalBook> { return this.http.post<PhysicalBook>(this.adminUrl, request); }
  update(id: number, request: PhysicalBookRequest): Observable<PhysicalBook> { return this.http.put<PhysicalBook>(`${this.adminUrl}/${id}`, request); }
  uploadCover(id: number, file: File): Observable<PhysicalBook> {
    const body = new FormData(); body.append('image', file);
    return this.http.put<PhysicalBook>(`${this.adminUrl}/${id}/cover`, body);
  }
  uploadPreview(id: number, position: number, file: File): Observable<PhysicalBook> {
    const body = new FormData(); body.append('image', file);
    return this.http.put<PhysicalBook>(`${this.adminUrl}/${id}/previews/${position}`, body);
  }
  deletePreview(id: number, position: number): Observable<PhysicalBook> {
    return this.http.delete<PhysicalBook>(`${this.adminUrl}/${id}/previews/${position}`);
  }
  publish(id: number, yes: boolean): Observable<PhysicalBook> { return this.http.post<PhysicalBook>(`${this.adminUrl}/${id}/${yes ? 'publish' : 'unpublish'}`, {}); }
  fulfillmentQueue(): Observable<ApiResponse<AdminPhysicalOrder[]>> { return this.http.get<ApiResponse<AdminPhysicalOrder[]>>(`${API_BASE_URL}/admin/orders/fulfillment`); }
  updateFulfillment(orderId:number,itemId:number,request:{status:string;courierName?:string;trackingNumber?:string;trackingUrl?:string}):Observable<ApiResponse<CustomerOrderItem>> { return this.http.patch<ApiResponse<CustomerOrderItem>>(`${API_BASE_URL}/admin/orders/${orderId}/items/${itemId}/fulfillment`,request); }
  pendingRefunds():Observable<ApiResponse<AdminRefund[]>> { return this.http.get<ApiResponse<AdminRefund[]>>(`${API_BASE_URL}/admin/refunds/pending`); }
  confirmRefund(id:number,providerRefundId:string):Observable<ApiResponse<unknown>> { return this.http.post<ApiResponse<unknown>>(`${API_BASE_URL}/admin/refunds/${id}/confirm`,{providerRefundId}); }
}

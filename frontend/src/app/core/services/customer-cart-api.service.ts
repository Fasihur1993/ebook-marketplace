import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../config/api.config';
import { CartItem } from '../models/cart-item.model';

export interface ServerCartItem extends CartItem { availableQuantity: number | null; requiresShipping: boolean; }
export interface ServerCart { items: ServerCartItem[]; }
@Injectable({ providedIn: 'root' })
export class CustomerCartApiService {
  private readonly http = inject(HttpClient); private readonly url = `${API_BASE_URL}/me/cart`;
  get(): Observable<ServerCart> { return this.http.get<ServerCart>(this.url); }
  merge(items: CartItem[]): Observable<ServerCart> { return this.http.post<ServerCart>(`${this.url}/merge`, items.map(({productType,productId,quantity})=>({productType,productId,quantity}))); }
  add(item: CartItem): Observable<ServerCart> { return this.http.post<ServerCart>(`${this.url}/items`, { productType:item.productType, productId:item.productId, quantity:item.quantity }); }
  set(item: CartItem): Observable<ServerCart> { return this.http.put<ServerCart>(`${this.url}/items/${item.productType}/${item.productId}`, { quantity:item.quantity }); }
  remove(item: Pick<CartItem,'productType'|'productId'>): Observable<ServerCart> { return this.http.delete<ServerCart>(`${this.url}/items/${item.productType}/${item.productId}`); }
  clear(): Observable<void> { return this.http.delete<void>(this.url); }
}

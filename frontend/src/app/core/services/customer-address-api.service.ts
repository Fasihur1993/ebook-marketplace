import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../config/api.config';
import { AddressRequest, CustomerAddress } from '../models/customer-address.model';

@Injectable({ providedIn:'root' })
export class CustomerAddressApiService {
  private readonly http=inject(HttpClient); private readonly url=`${API_BASE_URL}/me/addresses`;
  list():Observable<CustomerAddress[]>{return this.http.get<CustomerAddress[]>(this.url)}
  create(request:AddressRequest):Observable<CustomerAddress>{return this.http.post<CustomerAddress>(this.url,request)}
  update(id:number,request:AddressRequest):Observable<CustomerAddress>{return this.http.put<CustomerAddress>(`${this.url}/${id}`,request)}
  remove(id:number):Observable<void>{return this.http.delete<void>(`${this.url}/${id}`)}
  makeDefault(id:number):Observable<CustomerAddress>{return this.http.post<CustomerAddress>(`${this.url}/${id}/default`,{})}
}

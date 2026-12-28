import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../config/api.config';
import { ApiResponse } from '../models/api-response.model';
import { HeroCarouselSlide, HeroCarouselSlideUpdate } from '../models/hero-carousel.model';

@Injectable({ providedIn: 'root' })
export class HeroCarouselApiService {
  private readonly http = inject(HttpClient);
  private readonly publicUrl = `/${API_BASE_URL}/hero-carousel`;
  private readonly adminUrl = `/${API_BASE_URL}/admin/hero-carousel`;

  publicSlides(): Observable<ApiResponse<HeroCarouselSlide[]>> {
    return this.http.get<ApiResponse<HeroCarouselSlide[]>>(this.publicUrl);
  }

  adminSlides(): Observable<ApiResponse<HeroCarouselSlide[]>> {
    return this.http.get<ApiResponse<HeroCarouselSlide[]>>(this.adminUrl);
  }

  updateSlide(id: number, update: HeroCarouselSlideUpdate): Observable<ApiResponse<HeroCarouselSlide>> {
    return this.http.put<ApiResponse<HeroCarouselSlide>>(`${this.adminUrl}/${id}`, update);
  }

  uploadCover(slideId: number, position: number, file: File): Observable<ApiResponse<HeroCarouselSlide>> {
    const formData = new FormData();
    formData.append('image', file);
    return this.http.put<ApiResponse<HeroCarouselSlide>>(
      `${this.adminUrl}/${slideId}/covers/${position}/image`,
      formData,
    );
  }
}

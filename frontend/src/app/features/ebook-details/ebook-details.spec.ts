import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';
import { signal } from '@angular/core';
import { of } from 'rxjs';
import { EbookDetailsComponent } from './ebook-details';
import { EbookApiService } from '../../core/services/ebook-api.service';
import { CartService } from '../../core/services/cart.service';
import { OwnedBooksService } from '../../core/services/owned-books.service';
import { AuthStateService } from '../../core/services/auth-state.service';

describe('EbookDetailsComponent', () => {
  let component: EbookDetailsComponent;
  let fixture: ComponentFixture<EbookDetailsComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [EbookDetailsComponent],
      providers: [
        provideRouter([]),
        { provide: ActivatedRoute, useValue: { paramMap: of(convertToParamMap({ slug: 'sample' })) } },
        { provide: EbookApiService, useValue: { getEbookBySlug: () => of({ success: false, message: 'missing' }), getEbookCoverUrl: () => '', getEbookPreviews: () => of({ success: true, data: [] }) } },
        { provide: CartService, useValue: { addEbook: () => true, isInCart: () => false, itemCount: signal(0) } },
        { provide: OwnedBooksService, useValue: { ready: signal(true), isPurchased: () => false, retry: () => undefined } },
        { provide: AuthStateService, useValue: { isAuthenticated: signal(false), isAdmin: signal(false), logout: () => undefined } },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(EbookDetailsComponent);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});

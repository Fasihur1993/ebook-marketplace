import { CommonModule } from '@angular/common';
import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';

import { EbookApiService } from '../../core/services/ebook-api.service';
import { CartService } from '../../core/services/cart.service';
import { OwnedBooksService } from '../../core/services/owned-books.service';
import { Ebook } from '../../core/models/ebook.model';
import { StoreHeaderComponent } from '../../shared/components/store-header/store-header.component';
import { BlogApiService, BlogSummary } from '../../core/services/blog-api.service';
import { HeroImageCarouselComponent } from './hero-image-carousel.component';

@Component({
  selector: 'app-ebook-catalogue',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink, StoreHeaderComponent, HeroImageCarouselComponent],
  templateUrl: './ebook-catalogue.component.html',
  styleUrl: './ebook-catalogue.component.scss',
})
export class EbookCatalogueComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly ebookApi = inject(EbookApiService);
  private readonly blogApi = inject(BlogApiService);

  readonly cart = inject(CartService);
  readonly ownedBooks = inject(OwnedBooksService);

  readonly ebooks = signal<Ebook[]>([]);
  readonly loading = signal(false);
  readonly error = signal('');

  readonly currentPage = signal(0);
  readonly pageSize = 12;
  readonly totalPages = signal(0);
  readonly totalElements = signal(0);

  readonly searchTerm = signal('');
  readonly isHome = this.route.snapshot.routeConfig?.path === '';
  readonly pageTitle = computed(() => (this.isHome ? 'Books to return to' : 'Find your next read'));

  readonly failedCoverIds = signal<Set<number>>(new Set());
  readonly recentBlogs = signal<BlogSummary[]>([]);
  readonly blogsLoading = signal(false);
  readonly blogsError = signal(false);

  ngOnInit(): void {
    this.loadEbooks();
    if (this.isHome) this.loadRecentBlogs();
  }

  private loadRecentBlogs(): void {
    this.blogsLoading.set(true);
    this.blogApi.list().subscribe({
      next: (response) => {
        this.recentBlogs.set(response.content.slice(0, 3));
        this.blogsLoading.set(false);
      },
      error: () => {
        this.blogsError.set(true);
        this.blogsLoading.set(false);
      },
    });
  }

  loadEbooks(page: number = 0): void {
    this.loading.set(true);
    this.error.set('');
    this.failedCoverIds.set(new Set());

    this.ebookApi
      .getEbooks(page, this.pageSize, undefined, this.searchTerm().trim() || undefined)
      .subscribe({
        next: (response) => {
          if (!response.success || !response.data) {
            this.error.set(response.message || 'Unable to load ebooks.');
            this.ebooks.set([]);
            this.loading.set(false);
            return;
          }

          this.ebooks.set(response.data.ebooks);
          this.currentPage.set(response.data.page);
          this.totalPages.set(response.data.totalPages);
          this.totalElements.set(response.data.totalElements);
          this.loading.set(false);
        },
        error: (error) => {
          console.error('Failed to load ebooks:', error);
          this.error.set('Unable to connect to the bookstore. Please try again.');
          this.ebooks.set([]);
          this.loading.set(false);
        },
      });
  }

  addToCart(ebook: Ebook): void {
    if (!this.ownedBooks.ready() || this.ownedBooks.isPurchased(ebook.id)) return;
    this.cart.addEbook(ebook);
  }

  ebookCoverUrl(ebookId: number): string {
    return this.ebookApi.getEbookCoverUrl(ebookId);
  }

  onCoverError(ebookId: number): void {
    this.failedCoverIds.update((current) => {
      const updated = new Set(current);
      updated.add(ebookId);
      return updated;
    });
  }

  search(): void {
    this.loadEbooks(0);
  }

  clearSearch(): void {
    this.searchTerm.set('');
    this.loadEbooks(0);
  }

  previousPage(): void {
    if (this.currentPage() > 0) {
      this.loadEbooks(this.currentPage() - 1);
    }
  }

  nextPage(): void {
    if (this.currentPage() + 1 < this.totalPages()) {
      this.loadEbooks(this.currentPage() + 1);
    }
  }

  formatPrice(price: number, currency: string): string {
    return new Intl.NumberFormat('en-IN', {
      style: 'currency',
      currency,
      maximumFractionDigits: 2,
    }).format(price);
  }
}

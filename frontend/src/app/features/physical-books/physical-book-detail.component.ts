import { CurrencyPipe } from '@angular/common';
import { Component, inject, OnInit, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { PhysicalBook } from '../../core/models/physical-book.model';
import { CartService } from '../../core/services/cart.service';
import { PhysicalBookApiService } from '../../core/services/physical-book-api.service';

@Component({
  selector: 'app-physical-book-detail',
  standalone: true,
  imports: [CurrencyPipe, RouterLink],
  template: `
    <main class="detail">
      <a routerLink="/print-books" class="back">← Back to books</a>
      @if (loading()) { <p role="status">Loading book…</p> }
      @else if (book(); as item) {
        <article>
          <section class="gallery" role="region" aria-label="Book cover and preview images">
            <figure class="main-image">
              @if (displayImage(item); as image) {
                <img [src]="image" [alt]="item.title + (image === item.coverImageUrl ? ' cover' : ' preview image')" width="700" height="930">
              } @else {
                <div class="fallback" aria-label="No cover image available"><span aria-hidden="true">{{item.bindingType==='HARDCOVER'?'HB':'PB'}}</span></div>
              }
            </figure>
            @if (item.coverImageUrl || item.previewImages.length) {
              <div class="thumbnails" role="group" aria-label="Choose book image">
                @if (item.coverImageUrl) {
                  <button type="button" [class.selected]="displayImage(item)===item.coverImageUrl" (click)="selectImage(item.coverImageUrl)" aria-label="Show book cover">
                    <img [src]="item.coverImageUrl" alt="" width="96" height="128">
                  </button>
                }
                @for (preview of item.previewImages; track preview.position) {
                  <button type="button" [class.selected]="displayImage(item)===preview.imageUrl" (click)="selectImage(preview.imageUrl)" [attr.aria-label]="'Show preview image ' + preview.position">
                    <img [src]="preview.imageUrl" alt="" width="96" height="128">
                  </button>
                }
              </div>
            }
          </section>
          <div class="copy">
            <p class="eyebrow">Physical copy · {{item.bindingType.toLowerCase()}}</p>
            <h1>{{item.title}}</h1>
            <p class="description">{{item.description}}</p>
            <p class="stock" [class.out]="item.availableQuantity===0">{{stockLabel(item)}}</p>
            <dl><div><dt>ISBN</dt><dd>{{item.isbnPrint||'Not listed'}}</dd></div><div><dt>SKU</dt><dd>{{item.sku}}</dd></div><div><dt>Shipping weight</dt><dd>{{item.weightGrams}} g</dd></div></dl>
            <p class="price">{{item.price|currency:item.currency:'symbol-narrow':'1.2-2':'en-IN'}}</p>
            @if(item.availableQuantity===0){<button disabled>Out of stock</button>}@else if(cart.isInCart(item.id,'PHYSICAL')){<a class="action" routerLink="/cart">View cart</a>}@else{<button (click)="add(item)">Add to cart</button>}
          </div>
        </article>
      }
    </main>
  `,
  styles: [`
    .detail{width:100%;max-width:none;margin:0;padding:2rem clamp(18px,3vw,56px) 5rem;color:#282b25}.back{color:#8e473f;text-decoration:none}.detail article{display:grid;grid-template-columns:minmax(280px,.9fr) 1.1fr;gap:clamp(2rem,7vw,6rem);align-items:start;padding:3rem 0}.gallery{width:100%;max-width:520px;justify-self:center}.main-image{width:100%;margin:0;aspect-ratio:3/4;max-height:620px;overflow:hidden;background:#eeeae2;box-shadow:0 18px 45px #2222}.main-image>img,.fallback{width:100%;height:100%;object-fit:contain}.fallback{display:grid;place-items:center;background:linear-gradient(150deg,#d9d4c8,#eeeae2);color:#8e473f;font:italic 3rem Georgia}.thumbnails{display:flex;gap:.65rem;overflow-x:auto;padding:.9rem .1rem}.thumbnails button{flex:0 0 72px;aspect-ratio:3/4;padding:0;border:2px solid transparent;background:#eeeae2;cursor:pointer}.thumbnails button.selected{border-color:#8e473f}.thumbnails button:focus-visible,.copy button:focus-visible,.action:focus-visible{outline:2px solid #8e473f;outline-offset:3px}.thumbnails img{width:100%;height:100%;object-fit:cover}.copy h1{font:clamp(2.5rem,6vw,4rem)/1.1 Georgia,serif;margin:.5rem 0 1.2rem}.eyebrow{color:#8e473f;font-size:.75rem;letter-spacing:.14em;text-transform:uppercase}.description{white-space:pre-line;color:#64655e;line-height:1.8}.stock{color:#39704a}.stock.out{color:#a13d39}.detail dl{border-top:1px solid #ddd8ce;border-bottom:1px solid #ddd8ce;padding:.6rem 0}.detail dl div{display:flex;justify-content:space-between;padding:.35rem 0}.detail dt{color:#777}.detail dd{margin:0}.price{font-size:1.5rem;font-weight:700}.detail button:not(.thumbnails button),.action{display:inline-block;border:0;background:#8e473f;color:white;padding:.85rem 1.2rem;text-decoration:none;cursor:pointer}.detail button:disabled{background:#ddd;color:#666}@media(max-width:700px){.detail article{grid-template-columns:1fr}.gallery{max-width:420px}.main-image{max-height:520px}.copy h1{font-size:2.7rem}}
  `],
})
export class PhysicalBookDetailComponent implements OnInit {
  private readonly api = inject(PhysicalBookApiService);
  private readonly route = inject(ActivatedRoute);
  readonly cart = inject(CartService);
  readonly book = signal<PhysicalBook | null>(null);
  readonly loading = signal(true);
  readonly selectedImage = signal<string | null>(null);

  ngOnInit(): void {
    const slug = this.route.snapshot.paramMap.get('slug') || '';
    this.api.get(slug).subscribe({
      next: (response) => {
        const book = response.data;
        this.book.set(book);
        this.selectedImage.set(book?.coverImageUrl ?? book?.previewImages[0]?.imageUrl ?? null);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }

  displayImage(book: PhysicalBook): string | null {
    return this.selectedImage() ?? book.coverImageUrl ?? book.previewImages[0]?.imageUrl ?? null;
  }

  selectImage(imageUrl: string): void { this.selectedImage.set(imageUrl); }
  add(book: PhysicalBook): void { this.cart.addPhysicalBook({ productId: book.id, title: book.title, slug: book.slug, unitPrice: book.price, currency: book.currency }); }
  stockLabel(book: PhysicalBook): string { return book.availableQuantity === 0 ? 'Out of stock' : book.availableQuantity <= 3 ? `Only ${book.availableQuantity} left` : 'In stock'; }
}

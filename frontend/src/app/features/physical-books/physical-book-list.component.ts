import { CurrencyPipe } from '@angular/common';
import { Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { PhysicalBook } from '../../core/models/physical-book.model';
import { CartService } from '../../core/services/cart.service';
import { PhysicalBookApiService } from '../../core/services/physical-book-api.service';

@Component({
  selector: 'app-physical-book-list', standalone: true, imports: [CurrencyPipe, FormsModule, RouterLink],
  template: `
    <main class="print-page">
      <a class="back" routerLink="/">← Home</a>
      <header><p class="eyebrow">PRINT EDITIONS</p><h1>Books to hold.</h1><p>Thoughtful reads, made for the shelf and the bedside table.</p></header>
      <form (ngSubmit)="load()"><label class="sr-only" for="print-search">Search print books</label><input id="print-search" name="search" type="search" placeholder="Search print books" [(ngModel)]="search"/><button>Search</button></form>
      @if(loading()){<p class="state" role="status">Finding print editions…</p>}@else if(error()){<p class="state" role="alert">{{error()}}</p>}@else if(!books().length){<p class="state">No print editions are available yet.</p>}@else{
        <section class="grid" aria-label="Physical books">
          @for(book of books();track book.id){<article class="card"><a class="cover" [routerLink]="['/print-books',book.slug]">@if(book.coverImageUrl){<img [src]="book.coverImageUrl" [alt]="book.title + ' cover'" width="600" height="800" loading="lazy">}@else{<span aria-hidden="true">{{book.bindingType==='HARDCOVER'?'HB':'PB'}}</span>}</a><div class="copy"><p class="eyebrow">Physical Copy · {{book.bindingType.toLowerCase()}}</p><h2><a [routerLink]="['/print-books',book.slug]">{{book.title}}</a></h2><p class="description">{{book.description}}</p><p class="stock" [class.out]="book.availableQuantity===0">{{stockLabel(book)}}</p><div class="bottom"><strong>{{book.price|currency:book.currency:'symbol-narrow':'1.2-2':'en-IN'}}</strong>@if(book.availableQuantity===0){<button disabled>Out of stock</button>}@else if(cart.isInCart(book.id,'PHYSICAL')){<a routerLink="/cart">In your cart</a>}@else{<button (click)="add(book)">Add to cart</button>}</div></div></article>}
        </section>
      }
    </main>
  `,
  styles: [`
    .print-page{width:100%;max-width:none;margin:0;padding:2rem clamp(18px,3vw,56px) 5rem;color:#282b25}.back{color:#8e473f;text-decoration:none}.print-page header{padding:3rem 0 2rem}.eyebrow{margin:0 0 .55rem;color:#8e473f;font-size:.7rem;font-weight:700;letter-spacing:.15em;text-transform:uppercase}.print-page h1{font:clamp(3rem,7vw,5rem)/1.05 Georgia,serif;margin:.6rem 0}.print-page header>p:last-child,.description{color:#74756e;line-height:1.6}.print-page form{display:flex;gap:.6rem;max-width:440px;margin-bottom:2rem}.print-page input{min-width:0;flex:1;padding:.75rem 1rem;border:1px solid #d4cec1;background:#fffdf8}.print-page form button,.bottom button{border:0;background:#8e473f;color:#fff;padding:.75rem 1rem;cursor:pointer}.grid{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:2rem 1.5rem}@media(min-width:1600px){.grid{grid-template-columns:repeat(4,minmax(0,1fr))}}@media(min-width:2200px){.grid{grid-template-columns:repeat(5,minmax(0,1fr))}}.cover{aspect-ratio:3/4;display:grid;place-items:center;overflow:hidden;background:linear-gradient(150deg,#d9d4c8,#eeeae2);color:#8e473f;text-decoration:none}.cover img{width:100%;height:100%;object-fit:cover}.cover span{font:italic 3rem Georgia}.copy{padding-top:1rem}.copy h2{font:1.7rem Georgia,serif;margin:.4rem 0}.copy h2 a{color:inherit;text-decoration:none}.description{display:-webkit-box;-webkit-line-clamp:3;-webkit-box-orient:vertical;overflow:hidden;min-height:4.5rem}.stock{font-size:.85rem;color:#39704a}.stock.out{color:#a13d39}.bottom{display:flex;justify-content:space-between;align-items:center;gap:.5rem;padding-top:.75rem;border-top:1px solid #ddd8ce}.bottom a{color:#8e473f}.bottom button:disabled{background:#ddd;color:#666}.state{padding:3rem;text-align:center;color:#74756e}.sr-only{position:absolute;width:1px;height:1px;overflow:hidden;clip:rect(0,0,0,0)}@media(max-width:720px){.grid{grid-template-columns:repeat(2,minmax(0,1fr));gap:1.5rem 1rem}.copy h2{font-size:1.35rem}.description{min-height:0}.bottom{align-items:flex-start;flex-direction:column}}@media(max-width:440px){.grid{grid-template-columns:1fr}}
  `],
})
export class PhysicalBookListComponent implements OnInit {
  private readonly api=inject(PhysicalBookApiService); readonly cart=inject(CartService);
  readonly books=signal<PhysicalBook[]>([]); readonly loading=signal(true); readonly error=signal(''); search='';
  ngOnInit():void{this.load()}
  load():void{this.loading.set(true);this.error.set('');this.api.list(0,24,this.search).subscribe({next:r=>{this.books.set(r.data?.content??[]);this.loading.set(false)},error:()=>{this.error.set('Print editions could not load. Please try again.');this.loading.set(false)}})}
  add(book:PhysicalBook):void{this.cart.addPhysicalBook({productId:book.id,title:book.title,slug:book.slug,unitPrice:book.price,currency:book.currency})}
  stockLabel(book:PhysicalBook):string{return book.availableQuantity===0?'Out of stock':book.availableQuantity<=3?`Only ${book.availableQuantity} left`:'In stock'}
}

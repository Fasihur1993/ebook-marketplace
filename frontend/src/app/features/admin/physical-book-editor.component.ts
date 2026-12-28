import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnDestroy, OnInit, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { Category } from '../../core/models/category.model';
import { BindingType, PhysicalBook, PhysicalBookRequest } from '../../core/models/physical-book.model';
import { PhysicalBookApiService } from '../../core/services/physical-book-api.service';
import { AdminCategoryApiService } from './services/admin-category-api.service';

@Component({
  selector: 'app-physical-book-editor',
  standalone: true,
  imports: [ReactiveFormsModule],
  template: `
    <main class="editor">
      <p class="eyebrow">PRINT INVENTORY</p>
      <h1>{{ bookId() ? 'Edit print book' : 'New print book' }}</h1>
      <form [formGroup]="form" (ngSubmit)="save()">
        <label>Title<input formControlName="title" maxlength="200"></label>
        <label>Description<textarea formControlName="description" rows="6"></textarea></label>
        <div class="fields">
          <label>Price (INR)<input type="number" step="0.01" min="0.01" formControlName="price"></label>
          <label>Category<select formControlName="categoryId"><option [ngValue]="0">Select category</option>@for(category of categories();track category.id){@if(category.active){<option [ngValue]="category.id">{{category.name}}</option>}}</select></label>
          <label>SKU<input formControlName="sku" maxlength="80"></label>
          <label>Print ISBN <span>(optional)</span><input formControlName="isbnPrint" maxlength="20"></label>
          <label>Binding<select formControlName="bindingType"><option value="PAPERBACK">Paperback</option><option value="HARDCOVER">Hardcover</option></select></label>
          <label>Stock quantity<input type="number" min="0" formControlName="stockQuantity"></label>
          <label>Weight (grams)<input type="number" min="1" formControlName="weightGrams"></label>
          <label>Length (mm)<input type="number" min="1" formControlName="lengthMm"></label>
          <label>Width (mm)<input type="number" min="1" formControlName="widthMm"></label>
          <label>Height (mm)<input type="number" min="1" formControlName="heightMm"></label>
        </div>
        <p class="error" role="alert">{{error()}}</p>
        <button [disabled]="saving()||!!uploading()||form.invalid">{{saving()?'Saving…':bookId()?'Save changes':'Save draft'}}</button>
      </form>

      <section class="images" aria-labelledby="images-title">
        <h2 id="images-title">Cover and preview images</h2>
        <p class="hint">Add one cover and up to three preview images. Choose JPEG, PNG, or WebP files up to 5 MB.</p>
        <div class="image-grid">
          <article class="image-card">
            <h3>Cover image</h3>
            <div class="preview cover-preview">
              @if (imageSrc('cover', 0); as src) { <img [src]="src" alt="Print book cover preview" width="420" height="560"> }
              @else { <span aria-hidden="true">Cover preview</span> }
            </div>
            <label [for]="'cover-upload'">Choose cover image</label>
            <input id="cover-upload" type="file" accept="image/jpeg,image/png,image/webp" (change)="choose('cover', 0, $event)">
            <p class="file-name" aria-live="polite">{{fileName('cover',0)}}</p>
            @if (selected('cover',0) && bookId()) { <button type="button" class="upload" [disabled]="uploading()||saving()" (click)="upload('cover',0)">{{uploading()==='cover-0'?'Uploading…':'Upload cover'}}</button> }
            @if (imageError('cover',0)) { <p class="error" role="alert">{{imageError('cover',0)}}</p> }
          </article>

          @for (position of previewPositions; track position) {
            <article class="image-card">
              <h3>Preview {{position}}</h3>
              <div class="preview">
                @if (imageSrc('preview', position); as src) { <img [src]="src" [alt]="'Print book preview ' + position" width="420" height="560"> }
                @else { <span aria-hidden="true">Preview {{position}}</span> }
              </div>
              <label [for]="'preview-upload-' + position">Choose preview {{position}}</label>
              <input [id]="'preview-upload-' + position" type="file" accept="image/jpeg,image/png,image/webp" (change)="choose('preview', position, $event)">
              <p class="file-name" aria-live="polite">{{fileName('preview',position)}}</p>
              <div class="image-actions">
                @if (selected('preview',position) && bookId()) { <button type="button" class="upload" [disabled]="uploading()||saving()" (click)="upload('preview',position)">{{uploading()==='preview-' + position?'Uploading…':'Upload preview'}}</button> }
                @if (hasSavedPreview(position) && bookId()) { <button type="button" class="remove" [disabled]="uploading()||saving()" (click)="removePreview(position)">Remove</button> }
              </div>
              @if (imageError('preview',position)) { <p class="error" role="alert">{{imageError('preview',position)}}</p> }
            </article>
          }
        </div>
        @if (!bookId()) { <p class="hint">Save the book draft to upload the selected images.</p> }
        @if (imageNotice()) { <p class="success" role="status">{{imageNotice()}}</p> }
      </section>
    </main>
  `,
  styles: [`
    .editor{max-width:1050px;margin:auto;color:#282b25}.eyebrow{color:#8e473f;letter-spacing:.16em;font-size:.7rem}.editor h1{font:2.6rem Georgia,serif}.editor form{display:grid;gap:1rem}.editor label{display:grid;gap:.45rem;font-weight:650}.editor label span{font-weight:400;color:#777}.editor input,.editor textarea,.editor select{width:100%;padding:.75rem;border:1px solid #d4cec1;background:#fffdf8;font:inherit}.fields{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:1rem}.editor form>button,.upload{justify-self:start;padding:.8rem 1.2rem;border:0;background:#8e473f;color:white;cursor:pointer}.editor button:disabled{opacity:.55;cursor:wait}.error{color:#9c332e}.success{color:#286341}.images{margin-top:2.5rem;border-top:1px solid #ded9cf;padding-top:1.5rem}.images h2{font:2rem Georgia,serif;margin:.4rem 0}.hint{color:#6b6b64;line-height:1.5}.image-grid{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:1rem;margin-top:1.2rem}.image-card{min-width:0;padding:1rem;border:1px solid #ded9cf;background:#fffdf8}.image-card h3{margin:0 0 .8rem;font:1.2rem Georgia,serif}.preview{aspect-ratio:3/4;display:grid;place-items:center;overflow:hidden;background:linear-gradient(145deg,#e6e1d5,#f6f3ec);color:#7c7568}.cover-preview{max-width:260px}.preview img{width:100%;height:100%;object-fit:contain}.image-card>label{margin-top:.9rem;font-size:.84rem}.image-card input[type=file]{padding:.4rem 0;font-size:.75rem}.file-name{min-height:1.3rem;margin:.25rem 0;color:#666;font-size:.75rem;overflow-wrap:anywhere}.image-actions{display:flex;gap:.5rem;flex-wrap:wrap}.remove{padding:.75rem 1rem;border:1px solid #8e473f;background:transparent;color:#8e473f;cursor:pointer}@media(max-width:850px){.image-grid{grid-template-columns:repeat(2,minmax(0,1fr))}}@media(max-width:600px){.fields,.image-grid{grid-template-columns:1fr}.image-card{max-width:420px;width:100%}}
  `],
})
export class PhysicalBookEditorComponent implements OnInit, OnDestroy {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(PhysicalBookApiService);
  private readonly categoriesApi = inject(AdminCategoryApiService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  readonly id = Number(this.route.snapshot.paramMap.get('id')) || null;
  readonly bookId = signal<number | null>(this.id);
  readonly categories = signal<Category[]>([]);
  readonly book = signal<PhysicalBook | null>(null);
  readonly saving = signal(false);
  readonly uploading = signal('');
  readonly error = signal('');
  readonly imageNotice = signal('');
  readonly imageErrors = signal<Record<string, string>>({});
  readonly imageFiles = signal<Record<string, File>>({});
  readonly imagePreviews = signal<Record<string, string>>({});
  readonly previewPositions = [1, 2, 3];
  readonly form = this.fb.nonNullable.group({
    title: ['', [Validators.required, Validators.maxLength(200)]], description: ['', [Validators.required]],
    price: [0.01, [Validators.required, Validators.min(0.01)]], categoryId: [0, [Validators.required, Validators.min(1)]],
    sku: ['', [Validators.required]], isbnPrint: [''], bindingType: ['PAPERBACK' as BindingType],
    stockQuantity: [0, [Validators.min(0)]], weightGrams: [250, [Validators.min(1)]],
    lengthMm: [210, [Validators.min(1)]], widthMm: [140, [Validators.min(1)]], heightMm: [20, [Validators.min(1)]],
  });

  ngOnInit(): void {
    this.categoriesApi.getCategories().subscribe((response) => this.categories.set(response.data ?? []));
    if (this.id) {
      this.api.adminGet(this.id).subscribe({
        next: (book) => {
          this.book.set(book);
          this.form.patchValue({
            title: book.title, description: book.description, price: book.price, categoryId: book.categoryId,
            sku: book.sku, isbnPrint: book.isbnPrint ?? '', bindingType: book.bindingType,
            stockQuantity: book.stockQuantity, weightGrams: book.weightGrams, lengthMm: book.lengthMm,
            widthMm: book.widthMm, heightMm: book.heightMm,
          });
        },
        error: (error: unknown) => this.error.set(this.serverMessage(error, 'Book could not be loaded.')),
      });
    }
  }

  ngOnDestroy(): void { Object.values(this.imagePreviews()).forEach((url) => URL.revokeObjectURL(url)); }

  choose(kind: 'cover' | 'preview', position: number, event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    const key = this.key(kind, position);
    this.setImageError(key, '');
    if (!file) return;
    if (!['image/jpeg', 'image/png', 'image/webp'].includes(file.type)) {
      this.setImageError(key, 'Choose a JPEG, PNG, or WebP image.'); input.value = ''; return;
    }
    if (file.size > 5 * 1024 * 1024) {
      this.setImageError(key, 'Image must be 5 MB or smaller.'); input.value = ''; return;
    }
    const oldUrl = this.imagePreviews()[key];
    if (oldUrl) URL.revokeObjectURL(oldUrl);
    this.imageFiles.update((files) => ({ ...files, [key]: file }));
    this.imagePreviews.update((urls) => ({ ...urls, [key]: URL.createObjectURL(file) }));
    this.imageNotice.set('');
  }

  imageSrc(kind: 'cover' | 'preview', position: number): string | null {
    const key = this.key(kind, position);
    const local = this.imagePreviews()[key];
    if (local) return local;
    const book = this.book();
    const publicUrl = kind === 'cover' ? book?.coverImageUrl : book?.previewImages.find((image) => image.position === position)?.imageUrl;
    return publicUrl ? publicUrl.replace('/api/v1/physical-books/', '/api/v1/admin/physical-books/') : null;
  }

  fileName(kind: 'cover' | 'preview', position: number): string {
    const file = this.imageFiles()[this.key(kind, position)];
    if (file) return file.name;
    if (kind === 'cover') return this.book()?.coverImageUrl ? 'Saved cover image' : 'No cover image selected';
    return this.hasSavedPreview(position) ? 'Saved preview image' : 'No preview image selected';
  }

  selected(kind: 'cover' | 'preview', position: number): boolean { return !!this.imageFiles()[this.key(kind, position)]; }
  hasSavedPreview(position: number): boolean { return !!this.book()?.previewImages.some((image) => image.position === position); }
  imageError(kind: 'cover' | 'preview', position: number): string { return this.imageErrors()[this.key(kind, position)] || ''; }

  save(): void {
    if (this.form.invalid || this.saving()) { this.form.markAllAsTouched(); return; }
    this.saving.set(true); this.error.set('');
    const value = this.form.getRawValue();
    const request: PhysicalBookRequest = { ...value, isbnPrint: value.isbnPrint.trim() || null };
    const operation = this.bookId() ? this.api.update(this.bookId()!, request) : this.api.create(request);
    operation.subscribe({
      next: (book) => {
        this.book.set(book); this.bookId.set(book.id);
        const keys = Object.keys(this.imageFiles());
        if (keys.length) this.uploadQueue(keys, 0, book.id, !this.id);
        else { this.saving.set(false); if (!this.id) this.router.navigate(['/admin/physical-books', book.id]); }
      },
      error: (error: unknown) => { this.error.set(this.serverMessage(error, 'Book could not be saved.')); this.saving.set(false); },
    });
  }

  upload(kind: 'cover' | 'preview', position: number): void {
    const id = this.bookId();
    const file = this.imageFiles()[this.key(kind, position)];
    if (id && file) this.uploadOne(id, kind, position, file, () => undefined);
  }

  removePreview(position: number): void {
    const id = this.bookId(); if (!id) return;
    const key = this.key('preview', position); this.uploading.set(key); this.setImageError(key, '');
    this.api.deletePreview(id, position).subscribe({
      next: (book) => { this.book.set(book); this.uploading.set(''); this.imageNotice.set(`Preview ${position} removed.`); },
      error: (error: unknown) => { this.setImageError(key, this.serverMessage(error, 'Preview image could not be removed.')); this.uploading.set(''); },
    });
  }

  private uploadQueue(keys: string[], index: number, id: number, newlyCreated: boolean): void {
    if (index >= keys.length) {
      this.saving.set(false);
      const failed = keys.some((key) => !!this.imageErrors()[key]);
      if (failed) this.imageNotice.set('The book was saved. Re-select any image that failed and upload it separately.');
      else if (newlyCreated) this.router.navigate(['/admin/physical-books', id]);
      return;
    }
    const key = keys[index];
    const [kind, positionText] = key.split('-');
    const position = Number(positionText);
    const file = this.imageFiles()[key];
    if (!file) { this.uploadQueue(keys, index + 1, id, newlyCreated); return; }
    this.uploadOne(id, kind as 'cover' | 'preview', position, file, () => this.uploadQueue(keys, index + 1, id, newlyCreated));
  }

  private uploadOne(id: number, kind: 'cover' | 'preview', position: number, file: File, done: () => void): void {
    const key = this.key(kind, position); this.uploading.set(key); this.setImageError(key, '');
    const request = kind === 'cover' ? this.api.uploadCover(id, file) : this.api.uploadPreview(id, position, file);
    request.subscribe({
      next: (book) => {
        this.book.set(book); this.uploading.set('');
        const url = this.imagePreviews()[key]; if (url) URL.revokeObjectURL(url);
        this.imagePreviews.update((urls) => { const next = { ...urls }; delete next[key]; return next; });
        this.imageFiles.update((files) => { const next = { ...files }; delete next[key]; return next; });
        this.imageNotice.set(kind === 'cover' ? 'Cover image uploaded.' : `Preview ${position} uploaded.`);
        done();
      },
      error: (error: unknown) => {
        this.setImageError(key, this.serverMessage(error, 'Image upload failed.')); this.uploading.set(''); done();
      },
    });
  }

  private key(kind: 'cover' | 'preview', position: number): string { return `${kind}-${position}`; }
  private setImageError(key: string, message: string): void { this.imageErrors.update((errors) => ({ ...errors, [key]: message })); }
  private serverMessage(error: unknown, fallback: string): string {
    if (!(error instanceof HttpErrorResponse)) return fallback;
    const message = error.error?.message;
    if (typeof message === 'string' && message.trim()) return message;
    if (error.status === 0) return 'Could not reach the server. Check that the backend is running.';
    if (error.status === 401) return 'Your session expired. Sign in again as an administrator.';
    if (error.status === 403) return 'Your account does not have administrator access.';
    return `${fallback} (HTTP ${error.status})`;
  }
}

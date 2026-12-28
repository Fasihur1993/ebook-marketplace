import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, inject, OnDestroy, OnInit, signal } from '@angular/core';
import { FormArray, FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { HeroCarouselApiService } from '../../core/services/hero-carousel-api.service';
import { HeroCarouselSlide } from '../../core/models/hero-carousel.model';

const FALLBACK_IMAGES = [
  ['/images/ebooks/green-leaves.jpg', '/images/ebooks/botanical-flowers.jpg', '/images/ebooks/leaf-study.jpg'],
  ['/images/ebooks/botanical-flowers.jpg', '/images/ebooks/open-landscape.jpg', '/images/ebooks/green-leaves.jpg'],
  ['/images/ebooks/leaf-study.jpg', '/images/ebooks/open-landscape.jpg', '/images/ebooks/botanical-flowers.jpg'],
];

@Component({
  selector: 'app-hero-carousel-editor',
  standalone: true,
  imports: [ReactiveFormsModule],
  templateUrl: './hero-carousel-editor.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class HeroCarouselEditorComponent implements OnInit, OnDestroy {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(HeroCarouselApiService);
  readonly slides = signal<HeroCarouselSlide[]>([]);
  readonly loading = signal(true);
  readonly loadError = signal('');
  readonly busySlides = signal(new Set<number>());
  readonly busyCovers = signal(new Set<string>());
  readonly messages = signal<Record<number, string>>({});
  readonly errors = signal<Record<string, string>>({});
  readonly selectedFiles = signal<Record<string, File>>({});
  readonly previews = signal<Record<string, string>>({});
  readonly forms = new Map<number, FormGroup>();

  ngOnInit(): void {
    this.api.adminSlides().subscribe({
      next: (response) => {
        if (response.success && response.data) {
          this.slides.set(response.data);
          response.data.forEach((slide) => this.createForm(slide));
        } else this.loadError.set(response.message || 'The carousel content could not be loaded.');
        this.loading.set(false);
      },
      error: (error: unknown) => {
        this.loadError.set(this.serverMessage(error, 'The carousel content could not be loaded.'));
        this.loading.set(false);
      },
    });
  }

  ngOnDestroy(): void {
    Object.values(this.previews()).forEach((url) => URL.revokeObjectURL(url));
  }

  formFor(slideId: number): FormGroup {
    return this.forms.get(slideId)!;
  }

  coverArray(slideId: number): FormArray {
    return this.formFor(slideId).get('covers') as FormArray;
  }

  coverImage(slide: HeroCarouselSlide, position: number): string {
    const key = this.coverKey(slide.id, position);
    return this.previews()[key] || slide.covers.find((cover) => cover.position === position)?.imageUrl ||
      FALLBACK_IMAGES[slide.position - 1]?.[position - 1] || FALLBACK_IMAGES[0][0];
  }

  chooseImage(slide: HeroCarouselSlide, position: number, event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    const key = this.coverKey(slide.id, position);
    this.clearError(key);
    if (!file) return;
    if (!['image/jpeg', 'image/png', 'image/webp'].includes(file.type)) {
      this.setError(key, 'Choose a JPEG, PNG, or WebP image.');
      input.value = '';
      return;
    }
    if (file.size > 5 * 1024 * 1024) {
      this.setError(key, 'Image must be 5 MB or smaller.');
      input.value = '';
      return;
    }
    const previous = this.previews()[key];
    if (previous) URL.revokeObjectURL(previous);
    this.selectedFiles.update((items) => ({ ...items, [key]: file }));
    this.previews.update((items) => ({ ...items, [key]: URL.createObjectURL(file) }));
  }

  saveSlide(slide: HeroCarouselSlide): void {
    const form = this.formFor(slide.id);
    if (form.invalid || this.busySlides().has(slide.id)) {
      form.markAllAsTouched();
      return;
    }
    const covers = (form.getRawValue().covers as Array<{ position: number; title: string }>);
    this.busySlides.update((set) => new Set(set).add(slide.id));
    this.messages.update((state) => ({ ...state, [slide.id]: '' }));
    this.api.updateSlide(slide.id, {
      eyebrow: form.get('eyebrow')?.value,
      title: form.get('title')?.value,
      description: form.get('description')?.value,
      covers,
    }).subscribe({
      next: (response) => {
        if (response.success && response.data) {
          this.replaceSlide(response.data);
          this.messages.update((state) => ({ ...state, [slide.id]: 'Slide text saved and live on the homepage.' }));
        } else this.messages.update((state) => ({ ...state, [slide.id]: response.message || 'Could not save this slide.' }));
        this.finishSlide(slide.id);
      },
      error: (error: unknown) => {
        this.messages.update((state) => ({ ...state, [slide.id]: this.serverMessage(error, 'Could not save this slide.') }));
        this.finishSlide(slide.id);
      },
    });
  }

  uploadCover(slide: HeroCarouselSlide, position: number): void {
    const key = this.coverKey(slide.id, position);
    const file = this.selectedFiles()[key];
    if (!file || this.busyCovers().has(key)) return;
    this.busyCovers.update((set) => new Set(set).add(key));
    this.clearError(key);
    this.api.uploadCover(slide.id, position, file).subscribe({
      next: (response) => {
        if (response.success && response.data) {
          this.replaceSlide(response.data);
          this.selectedFiles.update((items) => { const next = { ...items }; delete next[key]; return next; });
          const preview = this.previews()[key];
          if (preview) URL.revokeObjectURL(preview);
          this.previews.update((items) => { const next = { ...items }; delete next[key]; return next; });
        } else this.setError(key, response.message || 'The image could not be uploaded.');
        this.busyCovers.update((set) => { const next = new Set(set); next.delete(key); return next; });
      },
      error: (error: unknown) => {
        this.setError(key, this.serverMessage(error, 'The image could not be uploaded.'));
        this.busyCovers.update((set) => { const next = new Set(set); next.delete(key); return next; });
      },
    });
  }

  private createForm(slide: HeroCarouselSlide): void {
    this.forms.set(slide.id, this.fb.group({
      eyebrow: [slide.eyebrow, [Validators.required, Validators.maxLength(120)]],
      title: [slide.title, [Validators.required, Validators.maxLength(200)]],
      description: [slide.description, [Validators.required, Validators.maxLength(1000)]],
      covers: this.fb.array(slide.covers.map((cover) => this.fb.group({
        position: [cover.position],
        title: [cover.title, [Validators.required, Validators.maxLength(120)]],
      }))),
    }));
  }

  private replaceSlide(updated: HeroCarouselSlide): void {
    this.slides.update((slides) => slides.map((slide) => slide.id === updated.id ? updated : slide));
  }

  private finishSlide(id: number): void {
    this.busySlides.update((set) => { const next = new Set(set); next.delete(id); return next; });
  }

  private coverKey(slideId: number, position: number): string { return `${slideId}-${position}`; }
  private clearError(key: string): void { this.errors.update((state) => ({ ...state, [key]: '' })); }
  private setError(key: string, message: string): void { this.errors.update((state) => ({ ...state, [key]: message })); }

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

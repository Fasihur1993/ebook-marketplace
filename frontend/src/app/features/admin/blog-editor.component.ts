import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { BlogApiService, BlogPost } from '../../core/services/blog-api.service';

@Component({
  selector: 'app-blog-editor',
  standalone: true,
  imports: [ReactiveFormsModule],
  template: `
    <main class="editor">
      <p class="eyebrow">BLOG EDITOR</p>
      <h1>{{ id ? 'Edit post' : 'New blog post' }}</h1>
      <p class="hint">Saved posts stay private drafts until you publish them.</p>

      <form [formGroup]="form" (ngSubmit)="save()">
        <label for="title">Title</label>
        <input id="title" formControlName="title" maxlength="200" placeholder="A title worth opening" />

        <label for="body">Post</label>
        <textarea id="body" formControlName="body" rows="18" maxlength="50000" placeholder="Write in plain text. Paragraph breaks are preserved."></textarea>

        <fieldset class="image-field">
          <legend>Featured image <span>(optional · JPEG, PNG or WebP · max 5 MB)</span></legend>
          <input #imageInput id="image" class="visually-hidden" type="file" accept="image/jpeg,image/png,image/webp" (change)="choose($event)" />
          <div class="image-picker-row">
            <button type="button" class="image-picker" (click)="imageInput.click()">Choose image</button>
            <span class="file-name" aria-live="polite">{{ selectedFileName() || (post()?.hasFeaturedImage ? 'A featured image is already saved' : 'No image selected') }}</span>
          </div>
          <p class="image-help">Choose an image from your device. It will upload when you save this post.</p>
        </fieldset>

        <p class="error" role="alert">{{ error() }}</p>
        <div class="actions">
          <button type="submit" [disabled]="saving() || form.invalid">{{ saving() ? 'Saving…' : 'Save draft' }}</button>
          @if (id) {
            <button type="button" class="publish" (click)="publish()" [disabled]="saving()">
              {{ post()?.status === 'PUBLISHED' ? 'Update published post' : 'Publish post' }}
            </button>
          }
        </div>
      </form>
    </main>
  `,
  styles: [`
    .editor{max-width:780px;margin:auto;color:#282b25}.eyebrow{letter-spacing:.16em;color:#8e473f;font-size:.7rem}
    .editor h1{font:2.7rem Georgia,serif;margin:.5rem 0}.hint{color:#73756e;margin-bottom:2rem}
    .editor form{display:grid;gap:.8rem}.editor form>label{font-weight:700;margin-top:.8rem}
    .editor input:not([type=file]),.editor textarea{padding:.85rem 1rem;border:1px solid #d4cec1;background:#fffdf8;font:inherit}
    .editor textarea{line-height:1.65;resize:vertical}.image-field{margin:1rem 0 0;padding:0;border:0}
    .image-field legend{font-weight:700}.image-field legend span{font-weight:400;color:#74756e;font-size:.85rem}
    .image-picker-row{display:flex;align-items:center;gap:1rem;margin-top:.75rem;flex-wrap:wrap}
    .image-picker{display:inline-flex;align-items:center;min-height:42px;padding:.65rem 1rem;border:1px solid #8e473f;background:#fff;color:#8e473f;font:600 .9rem inherit;cursor:pointer}
    .image-picker:hover{background:#f5ece8}.file-name{color:#56564f;font-size:.9rem}.image-help{margin:.5rem 0 0;color:#74756e;font-size:.82rem}
    .visually-hidden{position:absolute;width:1px;height:1px;padding:0;margin:-1px;overflow:hidden;clip:rect(0,0,0,0);white-space:nowrap;border:0}
    .visually-hidden:focus-visible+.image-picker{outline:2px solid #282b25;outline-offset:3px}
    .actions{display:flex;gap:.8rem;margin-top:1rem;flex-wrap:wrap}.actions button{background:#8e473f;color:white;border:0;padding:.85rem 1.2rem;cursor:pointer}
    .actions button:disabled{opacity:.6;cursor:wait}.actions .publish{background:#30362e}.error{color:#9c332e;min-height:1rem}
  `],
})
export class BlogEditorComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(BlogApiService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  readonly id = Number(this.route.snapshot.paramMap.get('id')) || null;
  readonly form = this.fb.nonNullable.group({
    title: ['', [Validators.required, Validators.maxLength(200)]],
    body: ['', [Validators.required, Validators.maxLength(50000)]],
  });
  readonly saving = signal(false);
  readonly error = signal('');
  readonly post = signal<BlogPost | null>(null);
  readonly selectedFileName = signal('');
  private file: File | null = null;

  ngOnInit(): void {
    if (!this.id) return;
    this.api.adminGet(this.id).subscribe({
      next: (post) => {
        this.post.set(post);
        this.form.patchValue({ title: post.title, body: post.body });
      },
      error: (error) => this.error.set(this.serverMessage(error, 'This post could not be loaded.')),
    });
  }

  choose(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0] ?? null;
    this.error.set('');
    if (file && !['image/jpeg', 'image/png', 'image/webp'].includes(file.type)) {
      this.file = null;
      this.selectedFileName.set('');
      this.error.set('Choose a JPEG, PNG, or WebP image.');
      input.value = '';
      return;
    }
    if (file && file.size > 5 * 1024 * 1024) {
      this.file = null;
      this.selectedFileName.set('');
      this.error.set('Image must be 5 MB or smaller.');
      input.value = '';
      return;
    }
    this.file = file;
    this.selectedFileName.set(file?.name ?? '');
  }

  save(): void {
    if (this.form.invalid || this.saving()) return;
    this.saving.set(true);
    this.error.set('');
    this.api.save(this.form.getRawValue(), this.id || undefined).subscribe({
      next: (post) => {
        this.post.set(post);
        const done = () => {
          this.saving.set(false);
          if (!this.id) this.router.navigate(['/admin/blogs', post.id]);
        };
        if (this.file) {
          this.api.upload(post.id, this.file).subscribe({
            next: done,
            error: (error) => {
              this.error.set(this.serverMessage(error, 'The post was saved, but the image upload failed.'));
              this.saving.set(false);
            },
          });
        } else {
          done();
        }
      },
      error: (error) => {
        this.error.set(this.serverMessage(error, 'The post could not be saved.'));
        this.saving.set(false);
      },
    });
  }

  publish(): void {
    const post = this.post();
    if (!post) return;
    this.saving.set(true);
    this.api.publish(post.id, post.status !== 'PUBLISHED').subscribe({
      next: (updated) => {
        this.post.set(updated);
        this.saving.set(false);
      },
      error: (error) => {
        this.error.set(this.serverMessage(error, 'The publishing change could not be saved.'));
        this.saving.set(false);
      },
    });
  }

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

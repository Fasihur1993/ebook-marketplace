import { DatePipe } from '@angular/common';
import { Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { AuthStateService } from '../../core/services/auth-state.service';
import { BlogApiService, BlogComment, BlogPost } from '../../core/services/blog-api.service';

@Component({
  selector: 'app-blog-detail',
  standalone: true,
  imports: [DatePipe, RouterLink, FormsModule],
  template: `
    <main class="article">
      <a routerLink="/blogs" class="back">← Back to blogs</a>
      @if (loading()) {
        <p role="status">Loading post…</p>
      } @else if (post(); as currentPost) {
        <header>
          <p class="eyebrow">{{ currentPost.publishedAt | date: 'MMMM d, y' }}</p>
          <h1>{{ currentPost.title }}</h1>
        </header>
        @if (currentPost.hasFeaturedImage) {
          <img class="hero" [src]="'/api/v1/blogs/' + currentPost.slug + '/image'" alt="" />
        }
        <div class="body">{{ currentPost.body }}</div>
        <section class="discussion">
          <h2>Comments</h2>
          @if (comments().length) {
            @for (comment of comments(); track comment.id) {
              <article class="comment">
                <p>{{ comment.body }}</p>
                <small>{{ comment.authorName }} · {{ comment.createdAt | date: 'mediumDate' }}</small>
              </article>
            }
          } @else {
            <p class="muted">No approved comments yet. Start the conversation.</p>
          }

          @if (!currentPost.commentsEnabled) {
            <p class="notice">Comments are currently closed for this post.</p>
          } @else if (sent()) {
            <p class="notice" role="status">Thank you. Your comment is awaiting approval.</p>
          } @else if (auth.isAuthenticated() && !auth.isAdmin()) {
            <form (ngSubmit)="submit()">
              <label for="comment">Add your thoughts</label>
              <textarea id="comment" name="comment" [(ngModel)]="draft" required maxlength="2000" rows="4"></textarea>
              <button [disabled]="sending() || !draft.trim()">{{ sending() ? 'Sending…' : 'Submit comment' }}</button>
            </form>
          } @else {
            <p class="muted"><a routerLink="/login">Sign in</a> as a customer to leave a comment.</p>
          }
        </section>
      } @else {
        <p class="notice" role="alert">This blog post could not be found.</p>
      }
    </main>
  `,
  styles: [`
    .article{max-width:800px;margin:auto;padding:2rem 1.25rem 5rem;color:#282b25}
    .back{color:#8e473f;text-decoration:none}.article header{text-align:center;padding:4rem 0 2rem}
    .eyebrow{letter-spacing:.16em;text-transform:uppercase;color:#86633e;font-size:.72rem}
    .article h1{font:clamp(2.7rem,7vw,5rem)/1.05 Georgia,serif;margin:1rem 0}
    .hero{width:100%;max-height:520px;object-fit:cover}
    .body{white-space:pre-line;font:1.15rem/1.9 Georgia,serif;margin:3rem auto;max-width:680px}
    .discussion{border-top:1px solid #ded8cb;padding-top:2rem}.discussion h2{font:2rem Georgia,serif}
    .comment{padding:1rem 0;border-bottom:1px solid #e5e0d8}.comment p{white-space:pre-line;line-height:1.6}
    .comment small,.muted{color:#74756e}.discussion form{display:grid;gap:.8rem;margin-top:2rem}
    .discussion textarea{padding:1rem;border:1px solid #cfc8bb;background:#fffdf8;font:inherit}
    .discussion button{justify-self:start;padding:.8rem 1.2rem;background:#8e473f;color:white;border:0;cursor:pointer}
    .notice{color:#8e473f;background:#f5ece8;padding:1rem}
  `],
})
export class BlogDetailComponent implements OnInit {
  private readonly api = inject(BlogApiService);
  private readonly route = inject(ActivatedRoute);
  readonly auth = inject(AuthStateService);
  readonly post = signal<BlogPost | null>(null);
  readonly comments = signal<BlogComment[]>([]);
  readonly loading = signal(true);
  readonly sending = signal(false);
  readonly sent = signal(false);
  draft = '';

  ngOnInit(): void {
    const slug = this.route.snapshot.paramMap.get('slug') || '';
    this.api.get(slug).subscribe({
      next: (post) => {
        this.post.set(post);
        this.loading.set(false);
        this.api.comments(slug).subscribe((page) => this.comments.set(page.content));
      },
      error: () => this.loading.set(false),
    });
  }

  submit(): void {
    const post = this.post();
    if (!post || !this.draft.trim()) return;
    this.sending.set(true);
    this.api.comment(post.slug, this.draft.trim()).subscribe({
      next: () => {
        this.sent.set(true);
        this.sending.set(false);
        this.draft = '';
      },
      error: () => this.sending.set(false),
    });
  }
}

import { DatePipe } from '@angular/common';
import { Component, inject, OnInit, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { BlogApiService, BlogPost } from '../../core/services/blog-api.service';

@Component({
  selector: 'app-blog-manager',
  standalone: true,
  imports: [DatePipe, RouterLink],
  template: `
    <section class="manager">
      <header>
        <div>
          <p class="eyebrow">EDITORIAL</p>
          <h1>Blog posts</h1>
          <p class="muted">Write, revise, and publish stories for your readers.</p>
        </div>
        <a class="primary" routerLink="/admin/blogs/create">Write a post</a>
      </header>
      @if (loading()) {
        <p role="status">Loading posts…</p>
      } @else if (!posts().length) {
        <div class="empty">Your blogs start with a story. <a routerLink="/admin/blogs/create">Create the first post</a>.</div>
      } @else {
        <div class="table">
          @for (post of posts(); track post.id) {
            <article>
              <div>
                <h2>{{ post.title }}</h2>
                <p>{{ post.status }} · {{ post.publishedAt ? (post.publishedAt | date: 'mediumDate') : 'Not published' }}</p>
              </div>
              <label class="toggle"><input type="checkbox" [checked]="post.commentsEnabled" (change)="toggle(post, $event)" /> Comments open</label>
              <div class="actions">
                <a [routerLink]="['/admin/blogs', post.id]">Edit</a>
                <button (click)="publish(post)">{{ post.status === 'PUBLISHED' ? 'Unpublish' : 'Publish' }}</button>
              </div>
            </article>
          }
        </div>
      }
    </section>
  `,
  styles: [`
    .manager{max-width:980px;margin:auto;color:#282b25}
    .manager header{display:flex;align-items:center;justify-content:space-between;gap:1rem;margin-bottom:2rem}
    .eyebrow{font-size:.7rem;letter-spacing:.16em;color:#8e473f}
    .manager h1{font:2.6rem Georgia,serif;margin:.4rem 0}.muted,.table p{color:#74756e}
    .primary,.actions button{background:#8e473f;color:white;padding:.75rem 1rem;text-decoration:none;border:0;cursor:pointer}
    .table{border-top:1px solid #ddd8ce}.table article{display:grid;grid-template-columns:1fr auto auto;align-items:center;gap:1.5rem;padding:1.2rem 0;border-bottom:1px solid #ddd8ce}
    .table h2{font:1.35rem Georgia,serif;margin:0}.table p{font-size:.8rem}.actions{display:flex;gap:1rem;align-items:center}
    .actions a{color:#8e473f}.toggle{font-size:.85rem}.empty{padding:2rem;background:#f5f2eb}
    @media(max-width:700px){.manager header{align-items:flex-start;flex-direction:column}.table article{grid-template-columns:1fr auto}.toggle{grid-row:2}.actions{grid-column:1/-1;justify-content:flex-end}}
  `],
})
export class BlogManagerComponent implements OnInit {
  private readonly api = inject(BlogApiService);
  readonly posts = signal<BlogPost[]>([]);
  readonly loading = signal(true);

  ngOnInit(): void { this.load(); }
  load(): void {
    this.api.adminList().subscribe((page) => {
      this.posts.set(page.content);
      this.loading.set(false);
    });
  }
  toggle(post: BlogPost, event: Event): void {
    const enabled = (event.target as HTMLInputElement).checked;
    this.api.commentsEnabled(post.id, enabled).subscribe((updated) => this.replace(updated));
  }
  publish(post: BlogPost): void {
    this.api.publish(post.id, post.status !== 'PUBLISHED').subscribe((updated) => this.replace(updated));
  }
  private replace(updated: BlogPost): void {
    this.posts.update((list) => list.map((post) => (post.id === updated.id ? updated : post)));
  }
}

import { DatePipe } from '@angular/common';
import { Component, inject, OnInit, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { BlogApiService, BlogSummary } from '../../core/services/blog-api.service';

@Component({
  selector: 'app-blog-list',
  standalone: true,
  imports: [RouterLink, DatePipe],
  template: `
    <main class="blogs">
      <a class="home-link" routerLink="/">← Back to home</a>
      <section class="intro">
        <p class="eyebrow">QALAM &amp; LEAF JOURNAL</p>
        <h1>Stories for <em>the curious.</em></h1>
        <p>Notes on books, ideas, and the lives we find between the pages.</p>
      </section>

      @if (loading()) {
        <p class="state" role="status">Gathering the latest stories…</p>
      } @else if (error()) {
        <p class="state" role="alert">{{ error() }} <button (click)="load()">Try again</button></p>
      } @else if (!posts().length) {
        <p class="state">Our blogs are finding their first story. Check back soon.</p>
      } @else {
        <section class="stories" aria-label="Latest blog posts">
          @for (post of posts(); track post.id; let first = $first) {
            <article class="story" [class.featured]="first">
              <a [routerLink]="['/blogs', post.slug]" class="cover" [attr.aria-label]="'Read ' + post.title">
                @if (post.hasFeaturedImage) {
                  <img [src]="'/api/v1/blogs/' + post.slug + '/image'" alt="" />
                } @else {
                  <span aria-hidden="true">RR</span>
                }
              </a>
              <div>
                <p class="eyebrow">{{ post.publishedAt | date: 'MMMM d, y' }}</p>
                <h2><a [routerLink]="['/blogs', post.slug]">{{ post.title }}</a></h2>
                <p class="excerpt">{{ post.excerpt }}</p>
                <a class="read" [routerLink]="['/blogs', post.slug]">Read post <span aria-hidden="true">↗</span></a>
              </div>
            </article>
          }
        </section>
      }
    </main>
  `,
  styles: [`
    .blogs{width:100%;max-width:none;margin:0;padding:clamp(2rem,7vw,6rem) clamp(18px,3vw,56px);color:#282b25}
    .home-link{display:inline-block;margin-bottom:1.5rem;color:#8e473f;text-decoration:none;font-size:.9rem;font-weight:650}
    .home-link:hover{text-decoration:underline;text-underline-offset:3px}
    .intro{text-align:center;max-width:720px;margin:0 auto 4rem}
    .eyebrow{font-size:.7rem;letter-spacing:.18em;color:#86633e;font-weight:700}
    .intro h1{font:clamp(3rem,7vw,5.7rem)/1.02 Georgia,serif;margin:1.2rem 0}
    .intro h1 em{color:#9c514b;font-weight:400}
    .intro>p:last-child,.excerpt{color:#6f706a;line-height:1.7}
    .stories{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:3rem 2rem}
    .story.featured{grid-column:1/-1;display:grid;grid-template-columns:1.1fr 1fr;gap:clamp(1.5rem,5vw,4rem);align-items:center}
    .cover{display:grid;place-items:center;aspect-ratio:4/3;background:#e4ddce;overflow:hidden;color:#9c514b;font:italic 4rem Georgia;text-decoration:none}
    .story:not(.featured) .cover{aspect-ratio:1.45}
    .cover img{width:100%;height:100%;object-fit:cover}
    .story h2{font:clamp(1.8rem,4vw,3.2rem)/1.1 Georgia,serif;margin:.7rem 0}
    .story:not(.featured) h2{font-size:2rem}
    .story h2 a{color:inherit;text-decoration:none}
    .read{display:inline-block;margin-top:1rem;color:#8e473f;text-decoration:none;font-size:.85rem;font-weight:700}
    .state{text-align:center;padding:4rem;color:#6f706a}
    @media(max-width:680px){.stories,.story.featured{grid-template-columns:1fr;gap:2rem}.intro{margin-bottom:2.5rem}.story:not(.featured) .cover{aspect-ratio:1.35}}
  `],
})
export class BlogListComponent implements OnInit {
  private readonly api = inject(BlogApiService);
  readonly posts = signal<BlogSummary[]>([]);
  readonly loading = signal(true);
  readonly error = signal('');

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.error.set('');
    this.api.list().subscribe({
      next: (page) => {
        this.posts.set(page.content);
        this.loading.set(false);
      },
      error: () => {
        this.error.set('The blogs could not load right now.');
        this.loading.set(false);
      },
    });
  }
}

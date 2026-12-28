import { ChangeDetectionStrategy, Component, DestroyRef, inject, OnInit, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { HeroCarouselApiService } from '../../core/services/hero-carousel-api.service';
import { HeroCarouselSlide } from '../../core/models/hero-carousel.model';

interface HeroCover {
  readonly position: number;
  readonly title: string;
  readonly image: string;
  readonly alt: string;
  readonly tint: string;
}

interface HeroSlide {
  readonly eyebrow: string;
  readonly title: string;
  readonly description: string;
  readonly covers: readonly HeroCover[];
}

@Component({
  selector: 'app-hero-image-carousel',
  standalone: true,
  imports: [RouterLink],
  templateUrl: './hero-image-carousel.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class HeroImageCarouselComponent implements OnInit {
  private readonly api = inject(HeroCarouselApiService);
  private readonly destroyRef = inject(DestroyRef);
  readonly activeIndex = signal(0);
  readonly failedImages = signal(new Set<string>());
  readonly slides = signal<readonly HeroSlide[]>(DEFAULT_SLIDES);
  private touchStartX: number | null = null;

  ngOnInit(): void {
    this.api.publicSlides().pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (response) => {
        if (response.success && response.data?.length === DEFAULT_SLIDES.length) {
          this.slides.set(response.data.map((slide) => toHeroSlide(slide)));
          this.failedImages.set(new Set());
        }
      },
    });
  }

  activeSlide(): HeroSlide {
    return this.slides()[this.activeIndex()] ?? DEFAULT_SLIDES[0];
  }

  move(direction: -1 | 1): void {
    const slideCount = this.slides().length;
    if (slideCount === 0) return;
    const nextIndex = (this.activeIndex() + direction + slideCount) % slideCount;
    this.activeIndex.set(nextIndex);
  }

  goTo(index: number): void {
    if (index >= 0 && index < this.slides().length) this.activeIndex.set(index);
  }

  onKeydown(event: KeyboardEvent): void {
    if (event.altKey || event.ctrlKey || event.metaKey || event.shiftKey) return;
    if (event.key === 'ArrowLeft') {
      event.preventDefault();
      this.move(-1);
    } else if (event.key === 'ArrowRight') {
      event.preventDefault();
      this.move(1);
    }
  }

  onTouchStart(event: TouchEvent): void {
    this.touchStartX = event.changedTouches[0]?.clientX ?? null;
  }

  onTouchEnd(event: TouchEvent): void {
    const endX = event.changedTouches[0]?.clientX;
    if (this.touchStartX === null || endX === undefined) return;
    const distance = endX - this.touchStartX;
    if (Math.abs(distance) > 42) this.move(distance > 0 ? -1 : 1);
    this.touchStartX = null;
  }

  onImageError(image: string): void {
    this.failedImages.update((current) => new Set(current).add(image));
  }

  coverTransform(index: number): string {
    if (index === 0) return 'translate(-100%, -50%) rotate(-10deg) scale(.82)';
    if (index === 2) return 'translate(0, -50%) rotate(9deg) scale(.82)';
    return 'translate(-50%, -50%) rotate(0deg) scale(1)';
  }
}

const DEFAULT_SLIDES: readonly HeroSlide[] = [
    {
      eyebrow: 'A considered collection of digital books',
      title: 'Good books make room for new ways of seeing.',
      description: 'Islamic learning, lasting ideas, and thoughtful stories for every reader.',
      covers: [
        { position: 1, title: 'Light on the Path', image: '/images/ebooks/green-leaves.jpg', alt: 'Close-up green leaves used as original book-cover artwork', tint: 'from-[#193a2a] via-[#466650] to-[#b89b5b]' },
        { position: 2, title: 'The Curious Reader', image: '/images/ebooks/botanical-flowers.jpg', alt: 'Flower study used as original book-cover artwork', tint: 'from-[#4d392b] via-[#8c7250] to-[#d3b875]' },
        { position: 3, title: 'A Life of Reflection', image: '/images/ebooks/leaf-study.jpg', alt: 'Leaf branches used as original book-cover artwork', tint: 'from-[#263c37] via-[#627c6c] to-[#c5a059]' },
      ],
    },
    {
      eyebrow: 'Classics, context, and new perspectives',
      title: 'Make space for learning that lasts.',
      description: 'Explore clear introductions to faith, history, literature, and the questions between them.',
      covers: [
        { position: 1, title: 'A Garden of Questions', image: '/images/ebooks/botanical-flowers.jpg', alt: 'Flower study used as original book-cover artwork', tint: 'from-[#493b34] via-[#9d765c] to-[#e1bf83]' },
        { position: 2, title: 'Notes for a New Day', image: '/images/ebooks/open-landscape.jpg', alt: 'Open landscape used as original book-cover artwork', tint: 'from-[#283c43] via-[#6e8c85] to-[#d5b47c]' },
        { position: 3, title: 'The Practice of Wonder', image: '/images/ebooks/green-leaves.jpg', alt: 'Green leaves used as original book-cover artwork', tint: 'from-[#17372a] via-[#567256] to-[#b9a16b]' },
      ],
    },
    {
      eyebrow: 'A little more time with the subjects that matter',
      title: 'Find a story worth returning to.',
      description: 'Browse independent voices, family reading, and digital editions chosen with care.',
      covers: [
        { position: 1, title: 'Room for Wonder', image: '/images/ebooks/leaf-study.jpg', alt: 'Leaf branches used as original book-cover artwork', tint: 'from-[#263c37] via-[#627c6c] to-[#c5a059]' },
        { position: 2, title: 'The Long Way Home', image: '/images/ebooks/open-landscape.jpg', alt: 'Open landscape used as original book-cover artwork', tint: 'from-[#283c43] via-[#6e8c85] to-[#d5b47c]' },
        { position: 3, title: 'Small Acts of Attention', image: '/images/ebooks/botanical-flowers.jpg', alt: 'Flower study used as original book-cover artwork', tint: 'from-[#4d392b] via-[#8c7250] to-[#d3b875]' },
      ],
    },
  ];

function toHeroSlide(slide: HeroCarouselSlide): HeroSlide {
  const defaults = DEFAULT_SLIDES[slide.position - 1] ?? DEFAULT_SLIDES[0];
  return {
    eyebrow: slide.eyebrow,
    title: slide.title,
    description: slide.description,
    covers: slide.covers.map((cover) => {
      const fallback = defaults.covers.find((item) => item.position === cover.position) ?? defaults.covers[0];
      return {
        position: cover.position,
        title: cover.title,
        image: cover.imageUrl ?? fallback.image,
        alt: fallback.alt,
        tint: fallback.tint,
      };
    }),
  };
}

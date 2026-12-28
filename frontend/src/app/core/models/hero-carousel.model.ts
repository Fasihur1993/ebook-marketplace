export interface HeroCarouselCover {
  position: number;
  title: string;
  imageUrl: string | null;
}

export interface HeroCarouselSlide {
  id: number;
  position: number;
  eyebrow: string;
  title: string;
  description: string;
  covers: HeroCarouselCover[];
}

export interface HeroCarouselSlideUpdate {
  eyebrow: string;
  title: string;
  description: string;
  covers: Array<{ position: number; title: string }>;
}

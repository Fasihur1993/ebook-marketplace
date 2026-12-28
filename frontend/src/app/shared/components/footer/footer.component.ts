import { ChangeDetectionStrategy, Component, signal } from '@angular/core';
import { RouterLink } from '@angular/router';

export interface FooterLink {
  readonly label: string;
  readonly path: string;
}

export interface FooterLinkGroup {
  readonly id: string;
  readonly title: string;
  readonly links: readonly FooterLink[];
}

export interface FooterSocialLink {
  readonly label: string;
  readonly href: string;
  readonly icon: 'facebook' | 'instagram' | 'x' | 'youtube';
}

@Component({
  selector: 'app-footer',
  standalone: true,
  imports: [RouterLink],
  templateUrl: './footer.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class FooterComponent {
  readonly currentYear = new Date().getFullYear();
  readonly openGroups = signal(new Set(['shop', 'service', 'about', 'contact']));
  readonly currency = signal('INR');

  readonly linkGroups: readonly FooterLinkGroup[] = [
    {
      id: 'shop',
      title: 'Shop',
      links: [
        { label: 'Bestsellers', path: '/bestsellers' },
        { label: 'New Releases', path: '/new-releases' },
        { label: 'Islamic Classics', path: '/shop/islamic-classics' },
        { label: 'Quran & Tafsir', path: '/shop/quran-tafsir' },
        { label: 'Fiction & Literature', path: '/shop/fiction-literature' },
        { label: "Children's Books", path: '/shop/children' },
        { label: 'Gift Cards', path: '/gift-cards' },
        { label: 'Book Bundles', path: '/book-bundles' },
      ],
    },
    {
      id: 'service',
      title: 'Customer service',
      links: [
        { label: 'Contact Us', path: '/contact' },
        { label: 'Track Your Order', path: '/account/orders' },
        { label: 'Shipping & Delivery', path: '/shipping' },
        { label: 'Returns & Refunds', path: '/returns' },
        { label: 'FAQ / Help Center', path: '/help' },
        { label: 'Bulk / Institutional Orders', path: '/bulk-orders' },
      ],
    },
    {
      id: 'about',
      title: 'About us',
      links: [
        { label: 'Our Story', path: '/about' },
        { label: 'Reading Guides & Blog', path: '/blogs' },
        { label: 'Author Events & Book Clubs', path: '/events' },
        { label: 'Careers', path: '/careers' },
        { label: 'Sustainability', path: '/sustainability' },
      ],
    },
  ];

  readonly contactGroup: FooterLinkGroup = {
    id: 'contact',
    title: 'Contact us',
    links: [],
  };

  readonly legalLinks: readonly FooterLink[] = [
    { label: 'Privacy Policy', path: '/privacy' },
    { label: 'Terms & Conditions', path: '/terms' },
  ];

  readonly socialLinks: readonly FooterSocialLink[] = [
    { label: 'Facebook', href: 'https://www.facebook.com/', icon: 'facebook' },
    { label: 'Instagram', href: 'https://www.instagram.com/', icon: 'instagram' },
    { label: 'X (Twitter)', href: 'https://x.com/', icon: 'x' },
    { label: 'YouTube', href: 'https://www.youtube.com/', icon: 'youtube' },
  ];

  readonly currencies = ['INR', 'USD', 'GBP', 'AED'] as const;

  toggleGroup(id: string): void {
    this.openGroups.update((current) => {
      const next = new Set(current);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });
  }

  setCurrency(value: string): void {
    if (this.currencies.some((currency) => currency === value)) this.currency.set(value);
  }
}

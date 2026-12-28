export type PhysicalBookStatus = 'DRAFT' | 'PUBLISHED' | 'UNPUBLISHED';
export type BindingType = 'PAPERBACK' | 'HARDCOVER';

export interface PhysicalBook {
  id: number;
  title: string;
  slug: string;
  description: string;
  price: number;
  currency: string;
  categoryId: number;
  categoryName: string;
  sku: string;
  isbnPrint: string | null;
  bindingType: BindingType;
  stockQuantity: number;
  reservedQuantity: number;
  availableQuantity: number;
  weightGrams: number;
  lengthMm: number;
  widthMm: number;
  heightMm: number;
  status: PhysicalBookStatus;
  requiresShipping: true;
  publishedAt: string | null;
  coverImageUrl: string | null;
  previewImages: PhysicalBookPreviewImage[];
}

export interface PhysicalBookPreviewImage {
  position: number;
  imageUrl: string;
}

export interface PhysicalBookRequest {
  title: string;
  description: string;
  price: number;
  categoryId: number;
  sku: string;
  isbnPrint: string | null;
  bindingType: BindingType;
  stockQuantity: number;
  weightGrams: number;
  lengthMm: number;
  widthMm: number;
  heightMm: number;
}

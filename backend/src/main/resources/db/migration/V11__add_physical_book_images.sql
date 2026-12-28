ALTER TABLE physical_books
    ADD COLUMN cover_image_content_type VARCHAR(100);

CREATE TABLE physical_book_preview_images (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    physical_book_id BIGINT NOT NULL REFERENCES physical_books(id) ON DELETE CASCADE,
    position INTEGER NOT NULL CHECK (position BETWEEN 1 AND 3),
    image_storage_path VARCHAR(500) NOT NULL,
    image_content_type VARCHAR(100) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_physical_book_preview_position UNIQUE (physical_book_id, position)
);

CREATE INDEX idx_physical_book_previews_book
    ON physical_book_preview_images(physical_book_id, position);

CREATE TABLE blog_posts (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    title VARCHAR(200) NOT NULL,
    slug VARCHAR(240) NOT NULL UNIQUE,
    body TEXT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    comments_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    featured_image_key VARCHAR(500),
    featured_image_content_type VARCHAR(100),
    created_by BIGINT NOT NULL,
    published_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_blog_posts_created_by FOREIGN KEY (created_by) REFERENCES users(id),
    CONSTRAINT chk_blog_posts_status CHECK (status IN ('DRAFT', 'PUBLISHED', 'UNPUBLISHED'))
);

CREATE INDEX idx_blog_posts_publication
    ON blog_posts(status, published_at DESC);

CREATE TABLE blog_comments (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    post_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    body VARCHAR(2000) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    reviewed_by BIGINT,
    reviewed_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_blog_comments_post FOREIGN KEY (post_id) REFERENCES blog_posts(id),
    CONSTRAINT fk_blog_comments_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_blog_comments_reviewed_by FOREIGN KEY (reviewed_by) REFERENCES users(id),
    CONSTRAINT chk_blog_comments_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED'))
);

CREATE INDEX idx_blog_comments_post_status_created
    ON blog_comments(post_id, status, created_at);

CREATE INDEX idx_blog_comments_status_created
    ON blog_comments(status, created_at);

CREATE TABLE hero_carousel_slides (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    position INTEGER NOT NULL UNIQUE CHECK (position BETWEEN 1 AND 3),
    eyebrow VARCHAR(120) NOT NULL,
    title VARCHAR(200) NOT NULL,
    description VARCHAR(1000) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE hero_carousel_covers (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    slide_id BIGINT NOT NULL REFERENCES hero_carousel_slides(id) ON DELETE CASCADE,
    position INTEGER NOT NULL CHECK (position BETWEEN 1 AND 3),
    title VARCHAR(120) NOT NULL,
    image_key VARCHAR(500),
    image_content_type VARCHAR(100),
    UNIQUE (slide_id, position)
);

INSERT INTO hero_carousel_slides (position, eyebrow, title, description) VALUES
    (1, 'A considered collection of digital books', 'Good books make room for new ways of seeing.', 'Islamic learning, lasting ideas, and thoughtful stories for every reader.'),
    (2, 'Classics, context, and new perspectives', 'Make space for learning that lasts.', 'Explore clear introductions to faith, history, literature, and the questions between them.'),
    (3, 'A little more time with the subjects that matter', 'Find a story worth returning to.', 'Browse independent voices, family reading, and digital editions chosen with care.');

INSERT INTO hero_carousel_covers (slide_id, position, title)
SELECT hero_slide.id, cover.position, cover.title
FROM hero_carousel_slides hero_slide
JOIN (
    VALUES
        (1, 1, 'Light on the Path'),
        (1, 2, 'The Curious Reader'),
        (1, 3, 'A Life of Reflection'),
        (2, 1, 'A Garden of Questions'),
        (2, 2, 'Notes for a New Day'),
        (2, 3, 'The Practice of Wonder'),
        (3, 1, 'Room for Wonder'),
        (3, 2, 'The Long Way Home'),
        (3, 3, 'Small Acts of Attention')
) AS cover(slide_position, position, title)
ON hero_slide.position = cover.slide_position;

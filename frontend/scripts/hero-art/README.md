# Hero carousel artwork

The hero is a standalone Angular 22 component using Signals, Tailwind CSS, and native touch/keyboard controls. It has no autoplay and no carousel dependency.

From `frontend/`, run:

```sh
npm ci
npm run download:hero-art
npm start
```

The downloader reads `scripts/hero-art/manifest.json`, checks each file's current Wikimedia Commons license metadata, and only downloads CC0 or public-domain images. It saves files locally in `public/images/ebooks/` and writes `licenses.json` with source URL, license, author, and SHA-256 checksum. Review those records and inspect the assets before publishing. The cover titles and layouts are original mockup copy; no real covers, identifiable people, or logos are used. Check trademark clearance separately if any text or graphics in a mockup resemble a real brand.

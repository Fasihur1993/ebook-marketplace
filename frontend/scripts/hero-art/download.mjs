import { createHash } from 'node:crypto';
import { mkdir, readFile, writeFile } from 'node:fs/promises';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const scriptDirectory = path.dirname(fileURLToPath(import.meta.url));
const manifestPath = path.resolve(process.argv[2] ?? path.join(scriptDirectory, 'manifest.json'));
const outputDirectory = path.resolve(scriptDirectory, '../../public/images/ebooks');
const userAgent = 'QalamAndLeafHeroArtDownloader/1.0 (local CC0 image manifest)';

function value(metadata, key) {
  return metadata?.[key]?.value?.trim() ?? '';
}

function plainText(html) {
  return html.replace(/<[^>]*>/g, ' ').replace(/&nbsp;/gi, ' ').replace(/&amp;/gi, '&')
    .replace(/&#39;|&apos;/gi, "'").replace(/&quot;/gi, '"').replace(/\s+/g, ' ').trim();
}

async function commonsMetadata(fileTitle) {
  const params = new URLSearchParams({
    action: 'query', format: 'json', formatversion: '2', prop: 'imageinfo',
    iiprop: 'url|extmetadata', titles: fileTitle,
  });
  const response = await fetch(`https://commons.wikimedia.org/w/api.php?${params}`, {
    headers: { 'User-Agent': userAgent },
  });
  if (!response.ok) throw new Error(`Commons API returned HTTP ${response.status} for ${fileTitle}`);
  const data = await response.json();
  const page = data.query?.pages?.[0];
  const image = page?.imageinfo?.[0];
  if (!page || page.missing || !image?.url) throw new Error(`Commons file not found: ${fileTitle}`);

  const license = value(image.extmetadata, 'LicenseShortName');
  if (!/\bcc0\b|public domain|public-domain/i.test(license)) {
    throw new Error(`Refusing ${fileTitle}: current license is not CC0 or public domain (${license || 'unknown'}).`);
  }
  return {
    url: image.url,
    license,
    author: plainText(value(image.extmetadata, 'Artist')) || 'Not stated on Commons file page',
    width: image.width,
    height: image.height,
  };
}

async function main() {
  const manifest = JSON.parse(await readFile(manifestPath, 'utf8'));
  if (!Array.isArray(manifest.assets) || manifest.assets.length === 0) {
    throw new Error('The manifest needs at least one asset.');
  }
  await mkdir(outputDirectory, { recursive: true });
  const records = [];

  for (const asset of manifest.assets) {
    if (!/^[-a-z0-9][-_a-z0-9]*\.jpe?g$/i.test(asset.filename)) throw new Error(`Unsafe filename: ${asset.filename}`);
    if (!asset.fileTitle?.startsWith('File:') || !asset.sourceUrl?.startsWith('https://commons.wikimedia.org/wiki/File:')) {
      throw new Error(`Each item needs a Commons file title and source URL: ${asset.filename}`);
    }

    const metadata = await commonsMetadata(asset.fileTitle);
    const response = await fetch(metadata.url, { headers: { 'User-Agent': userAgent } });
    if (!response.ok) throw new Error(`Download failed for ${asset.fileTitle}: HTTP ${response.status}`);
    const bytes = Buffer.from(await response.arrayBuffer());
    if (!bytes.length) throw new Error(`Downloaded empty image: ${asset.fileTitle}`);
    const sha256 = createHash('sha256').update(bytes).digest('hex');
    await writeFile(path.join(outputDirectory, asset.filename), bytes);

    records.push({
      filename: asset.filename,
      sourceUrl: asset.sourceUrl,
      license: metadata.license,
      author: metadata.author,
      sha256,
      width: metadata.width,
      height: metadata.height,
      retrievedAt: new Date().toISOString(),
    });
    console.log(`Saved ${asset.filename}`);
  }

  await writeFile(path.join(outputDirectory, 'licenses.json'), `${JSON.stringify({ source: manifest.source, assets: records }, null, 2)}\n`);
  console.log('Wrote public/images/ebooks/licenses.json with source, license, author, and SHA-256 records.');
}

main().catch((error) => {
  console.error(error instanceof Error ? error.message : error);
  process.exitCode = 1;
});

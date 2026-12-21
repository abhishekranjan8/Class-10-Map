import { promises as fs } from 'node:fs';
import path from 'node:path';
import crypto from 'node:crypto';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const PUBLIC_DIR = path.join(__dirname, 'public');
const SRC_DIR = path.join(__dirname, 'src');
const DIST_DIR = path.join(__dirname, 'dist');

async function removeDir(dir) {
  await fs.rm(dir, { recursive: true, force: true });
}

async function copyRecursive(src, dest, excludeRel = new Set(), root = src) {
  const entries = await fs.readdir(src, { withFileTypes: true });
  await fs.mkdir(dest, { recursive: true });
  for (const entry of entries) {
    const srcPath = path.join(src, entry.name);
    const rel = path.relative(root, srcPath).replace(/\\/g, '/');
    if (excludeRel.has(rel)) continue;
    const destPath = path.join(dest, entry.name);
    if (entry.isDirectory()) {
      await copyRecursive(srcPath, destPath, excludeRel, root);
    } else if (entry.isFile()) {
      await fs.copyFile(srcPath, destPath);
    }
  }
}

async function walkFiles(dir, root = dir) {
  const results = [];
  const entries = await fs.readdir(dir, { withFileTypes: true });
  for (const entry of entries) {
    const full = path.join(dir, entry.name);
    if (entry.isDirectory()) {
      results.push(...(await walkFiles(full, root)));
    } else if (entry.isFile()) {
      results.push(path.relative(root, full).replace(/\\/g, '/'));
    }
  }
  return results.sort();
}

async function verifyExists(rel) {
  const full = path.join(DIST_DIR, rel);
  try {
    const stat = await fs.stat(full);
    if (!stat.isFile() || stat.size === 0) {
      throw new Error(`Empty or invalid file: ${rel}`);
    }
    return stat.size;
  } catch (err) {
    throw new Error(`Missing required build file: dist/${rel} (${err.message})`);
  }
}

async function build() {
  const start = Date.now();
  await removeDir(DIST_DIR);
  await fs.mkdir(DIST_DIR, { recursive: true });

  // 1. Copy public/ (manifest, icons, 4K map, state mask, map_data.json)
  await copyRecursive(PUBLIC_DIR, DIST_DIR);

  // 2. Copy src/ (HTML, CSS, ES modules) excluding sw.template.js
  await copyRecursive(SRC_DIR, DIST_DIR, new Set(['sw.template.js']));

  // 3. Verify critical files exist
  const required = [
    'index.html',
    'styles.css',
    'app.js',
    'mapCanvas.js',
    'manifest.json',
    'icons/icon-192.png',
    'icons/icon-512.png',
    'icons/icon-512-maskable.png',
    'icons/apple-touch-icon.png',
    'assets/india_political_map.png',
    'assets/india_state_mask.png',
    'assets/map_data.json'
  ];
  for (const rel of required) {
    await verifyExists(rel);
  }

  // 4. Validate manifest JSON & referenced icon paths
  const manifestRaw = await fs.readFile(path.join(DIST_DIR, 'manifest.json'), 'utf8');
  const manifest = JSON.parse(manifestRaw);
  for (const icon of manifest.icons || []) {
    const cleanRel = icon.src.replace(/^\.\//, '');
    await verifyExists(cleanRel);
  }

  // 5. Gather every file in dist/ to build deterministic cache hash + precache list
  const files = (await walkFiles(DIST_DIR)).filter((f) => f !== 'sw.js');
  const hasher = crypto.createHash('sha256');
  let totalBytes = 0;
  for (const rel of files) {
    const buf = await fs.readFile(path.join(DIST_DIR, rel));
    totalBytes += buf.length;
    hasher.update(rel);
    hasher.update(buf);
  }
  const cacheVersion = hasher.digest('hex').slice(0, 12);

  // Always include './' and './index.html' plus every built file (relative URLs)
  const precacheUrls = Array.from(new Set(['./', ...files.map((f) => `./${f}`)]));

  // 6. Stamp dist/sw.js
  const swTemplate = await fs.readFile(path.join(SRC_DIR, 'sw.template.js'), 'utf8');
  const swOutput = swTemplate
    .replace('__CACHE_VERSION__', cacheVersion)
    .replace('__PRECACHE_URLS__', JSON.stringify(precacheUrls, null, 2));
  await fs.writeFile(path.join(DIST_DIR, 'sw.js'), swOutput, 'utf8');

  // 7. Write Netlify _headers / _redirects safely into dist/ as well (works even with drag-and-drop deploy!)
  await fs.writeFile(
    path.join(DIST_DIR, '_headers'),
    [
      '/sw.js',
      '  Cache-Control: no-cache, no-store, must-revalidate',
      '  Service-Worker-Allowed: /',
      '/manifest.json',
      '  Content-Type: application/manifest+json; charset=utf-8',
      '  Cache-Control: no-cache',
      '/index.html',
      '  Cache-Control: no-cache, must-revalidate',
      '/assets/*',
      '  Cache-Control: public, max-age=31536000, immutable',
      ''
    ].join('\n'),
    'utf8'
  );
  await fs.writeFile(path.join(DIST_DIR, '_redirects'), '/* /index.html 200\n', 'utf8');

  const elapsed = Date.now() - start;
  console.log(
    `PinPoint SST PWA build complete in ${elapsed}ms\n` +
      `  cacheVersion : pinpoint-sst-${cacheVersion}\n` +
      `  precached    : ${precacheUrls.length} URLs (${(totalBytes / 1024).toFixed(1)} KB)\n` +
      `  output       : dist/`
  );
}

build().catch((err) => {
  console.error('BUILD FAILED:', err);
  process.exit(1);
});

// Assembles the static site in dist/ with no dependencies:
//   dist/index.html      landing page
//   dist/ios/            iOS prototype (self-contained)
//   dist/android/        Android prototype (self-contained)
// Each platform folder gets its own copy of the shared core, runtime, Tally and React,
// because the runtime loads components from the page's own folder.
// Usage: node build.mjs
import { cpSync, rmSync, mkdirSync, readdirSync, writeFileSync, readFileSync } from 'node:fs';
import { join, dirname } from 'node:path';
import { fileURLToPath } from 'node:url';

const root = dirname(fileURLToPath(import.meta.url));
const src = join(root, 'src');
const dist = join(root, 'dist');

rmSync(dist, { recursive: true, force: true });
mkdirSync(dist, { recursive: true });

const shared = readdirSync(join(src, 'shared'));
for (const platform of ['ios', 'android']) {
  const out = join(dist, platform);
  cpSync(join(src, platform), out, { recursive: true });
  for (const f of shared) cpSync(join(src, 'shared', f), join(out, f));
  cpSync(join(src, 'vendor'), join(out, 'vendor'), { recursive: true });
}
for (const f of readdirSync(join(src, 'site'))) cpSync(join(src, 'site', f), join(dist, f), { recursive: true });

const version = JSON.parse(readFileSync(join(root, 'package.json'), 'utf8')).version;
// On Cloudflare Pages the commit and branch are recorded too, so a deployment can be matched to its commit.
const commit = process.env.CF_PAGES_COMMIT_SHA ? `, commit ${process.env.CF_PAGES_COMMIT_SHA} (${process.env.CF_PAGES_BRANCH})` : '';
writeFileSync(join(dist, 'build.txt'), `Daily Tasks web prototypes ${version}, built ${new Date().toISOString()}${commit}\n`);
console.log('Built dist/ (index, ios, android)');

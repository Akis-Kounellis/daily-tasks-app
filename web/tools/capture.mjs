// Portfolio screenshots taken from the real, built prototypes (dist/). Usage: node build.mjs && node tools/capture.mjs
// Every image is a capture of the working interface in Chromium; nothing is drawn or edited by hand.
// Output: docs/screens/{ios,android,compare,desktop}/*.png (listed in docs/portfolio-assets.md).
import { chromium } from 'playwright';
import { mkdirSync, writeFileSync, readFileSync } from 'node:fs';
import { serve } from '../serve.mjs';

const PORT = 4190, BASE = `http://localhost:${PORT}`;
const OUT = new URL('../docs/screens/', import.meta.url).pathname;
for (const d of ['ios', 'android', 'compare', 'desktop']) mkdirSync(OUT + d, { recursive: true });

const server = await serve(PORT);
const browser = await chromium.launch();
const wait = (p, ms) => p.waitForTimeout(ms);
const L = {
  ios: { pick: /Pick a Date/, create: 'Add task', edit: 'Edit task' },
  android: { pick: /Pick a date/, create: 'Create', edit: 'Edit task' }
};

async function phone(plat, scheme = 'light') {
  const ctx = await browser.newContext({ viewport: { width: 390, height: 844 }, deviceScaleFactor: 2, hasTouch: true, isMobile: true, colorScheme: scheme });
  const page = await ctx.newPage();
  return { ctx, page };
}
async function open(page, plat, query = '', skipWelcome = true) {
  await page.goto(`${BASE}/${plat}/${query}`);
  await page.waitForSelector('[data-layer]', { state: 'attached' }); await wait(page, 900);
  const gs = page.getByRole('button', { name: /get started/i });
  if (skipWelcome && await gs.isVisible().catch(() => false)) { await gs.click(); await wait(page, 600); }
}
// Blur so no focus ring is captured unless the shot is about focus.
const shot = async (page, path) => { await page.mouse.move(0, 0); await page.evaluate(() => document.activeElement && document.activeElement.blur && document.activeElement.blur()); await wait(page, 250); await page.screenshot({ path: OUT + path }); };
const fab = page => page.locator('[data-fab] button').click();
const row = (page, t) => page.locator('[data-open]', { hasText: t });

const captured = [];
async function capture(plat, name, scheme, steps, keepFocus = false) {
  const { ctx, page } = await phone(plat, scheme);
  await steps(page);
  const path = `${plat}/${name}.png`;
  if (keepFocus) { await page.mouse.move(0, 0); await wait(page, 250); await page.screenshot({ path: OUT + path }); } else await shot(page, path);
  captured.push(path); await ctx.close();
}

for (const plat of ['ios', 'android']) {
  const l = L[plat];
  await capture(plat, '01-welcome', 'light', p => open(p, plat, '', false));
  await capture(plat, '02-today', 'light', p => open(p, plat));
  await capture(plat, '03-today-dark', 'dark', p => open(p, plat));
  await capture(plat, '04-new-task', 'light', async p => { await open(p, plat); await fab(p); await wait(p, 600); await p.locator('[data-layer="sheet"] #in-title').fill('Water the plants'); });
  await capture(plat, '05-validation', 'light', async p => { await open(p, plat); await fab(p); await wait(p, 600); await p.getByRole('button', { name: l.create }).click(); await wait(p, 400); }, true);
  await capture(plat, '06-date-picker', 'light', async p => { await open(p, plat); await fab(p); await wait(p, 600); await p.locator('[data-layer="sheet"] #in-title').fill('Plan the weekend'); await p.getByRole('button', { name: l.pick }).click(); await wait(p, 700); });
  await capture(plat, '07-details', 'light', async p => { await open(p, plat); await row(p, 'Renew car registration').click(); await wait(p, 700); });
  await capture(plat, '08-edit', 'light', async p => { await open(p, plat); await row(p, 'Renew car registration').click(); await wait(p, 600); await p.getByRole('button', { name: l.edit }).click(); await wait(p, 800); });
  await capture(plat, '09-delete-confirmation', 'light', async p => { await open(p, plat); await row(p, 'Book dentist appointment').click(); await wait(p, 600); await p.getByRole('button', { name: 'Delete task' }).click(); await wait(p, 600); });
  await capture(plat, '10-complete-undo', 'light', async p => { await open(p, plat); await p.getByLabel('Complete task: Review pull request #482').check(); await wait(p, 600); });
  await capture(plat, '11-filter-completed', 'light', async p => { await open(p, plat); await p.getByRole('button', { name: 'Completed', exact: true }).first().click(); await wait(p, 500); });
  await capture(plat, '12-menu', 'light', async p => { await open(p, plat); await p.getByRole('button', { name: 'More options' }).click(); await wait(p, 600); });
  await capture(plat, '13-empty', 'light', p => open(p, plat, '?state=empty').then(() => wait(p, 1200)));
  await capture(plat, '14-load-error', 'light', async p => { await open(p, plat); await p.goto(`${BASE}/${plat}/?state=error`); await wait(p, 1800); });
  await capture(plat, '15-all-done', 'light', async p => {
    // Complete the tasks due today and the overdue one (the "today" set in core.js), as a visitor would.
    await open(p, plat);
    for (const t of ['Renew car registration', 'Submit Q4 budget draft to Priya', 'Review pull request #482']) {
      await p.getByLabel('Complete task: ' + t).check(); await wait(p, 1500);
    }
    await wait(p, 800);
    // Close the confirmation toast so the screen shows the resting "All done" state, not a transition.
    const close = p.locator('[data-toast] [aria-label="Dismiss"], .m3-snackbar button').last();
    if (await close.count()) { await close.click(); await wait(p, 600); }
    await p.evaluate(() => { const m = document.querySelector('[data-layer="app"] main'); if (m) m.scrollTop = 0; }); await wait(p, 600);
  });
  await capture(plat, '16-keyboard-focus', 'light', async p => { await open(p, plat); for (let i = 0; i < 6; i++) { await p.keyboard.press('Tab'); await wait(p, 120); } }, true);
  if (plat === 'ios') await capture(plat, '17-swipe-delete', 'light', async p => {
    await open(p, plat);
    const r = p.locator('[data-swipe]').nth(1), b = await r.boundingBox();
    await p.mouse.move(b.x + b.width - 20, b.y + b.height / 2); await p.mouse.down();
    for (let i = 1; i <= 10; i++) await p.mouse.move(b.x + b.width - 20 - i * 10, b.y + b.height / 2);
    await p.mouse.up(); await wait(p, 500);
  });
  console.log(plat, 'done');
}

// Desktop: the device-frame presentation visitors see on a laptop.
for (const plat of ['ios', 'android']) for (const scheme of ['light', 'dark']) {
  const ctx = await browser.newContext({ viewport: { width: 1440, height: 900 }, deviceScaleFactor: 2, colorScheme: scheme });
  const p = await ctx.newPage(); await open(p, plat);
  await shot(p, `desktop/${plat}-${scheme}.png`); captured.push(`desktop/${plat}-${scheme}.png`); await ctx.close();
}
{
  const ctx = await browser.newContext({ viewport: { width: 1440, height: 900 }, deviceScaleFactor: 2 });
  const p = await ctx.newPage(); await p.goto(`${BASE}/`); await wait(p, 400);
  await shot(p, 'desktop/landing.png'); captured.push('desktop/landing.png'); await ctx.close();
}

// Side by side: the same screen on both platforms, captured above, placed next to each other with labels.
const pairs = [['02-today', 'Today'], ['03-today-dark', 'Today, dark'], ['04-new-task', 'New task'], ['05-validation', 'Validation'],
  ['06-date-picker', 'Date picker'], ['07-details', 'Task details'], ['09-delete-confirmation', 'Delete confirmation'],
  ['10-complete-undo', 'Complete with Undo'], ['12-menu', 'More options menu'], ['13-empty', 'Empty state']];
{
  const ctx = await browser.newContext({ viewport: { width: 1000, height: 1000 }, deviceScaleFactor: 2 });
  const p = await ctx.newPage();
  for (const [n, title] of pairs) {
    const img = f => 'data:image/png;base64,' + readFileSync(OUT + f).toString('base64');
    await p.setContent(`<!doctype html><html><body style="margin:0;background:#EEEAE6;font:600 28px/1.2 system-ui,sans-serif;color:#1F1B18">
      <div id="c" style="display:inline-flex;gap:56px;padding:56px 64px 64px">
        ${['ios', 'android'].map(pl => `<figure style="margin:0"><figcaption style="margin:0 0 20px 8px">${pl === 'ios' ? 'iOS' : 'Android'} · ${title}</figcaption>
          <img src="${img(`${pl}/${n}.png`)}" style="display:block;width:390px;height:844px;border-radius:44px;box-shadow:0 12px 40px rgba(0,0,0,.18)"></figure>`).join('')}
      </div></body></html>`);
    await wait(p, 200);
    await p.locator('#c').screenshot({ path: `${OUT}compare/${n}.png` }); captured.push(`compare/${n}.png`);
  }
  await ctx.close();
}

await browser.close(); server.close();
writeFileSync(OUT + 'manifest.json', JSON.stringify({ capturedAt: new Date().toISOString(), note: 'Captured from dist/ with Playwright Chromium. Phone: 390 x 844 CSS px at 2x. Desktop: 1440 x 900 at 2x.', files: captured }, null, 2));
console.log(captured.length, 'screens');

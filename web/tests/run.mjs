// Daily Tasks web prototypes: functional, responsive and accessibility tests.
// Runs against dist/ with Playwright (Chromium) and axe-core. Usage: npm test
// Writes tests/results.json (used by docs/accessibility-report.md) and exits non-zero on any failure.
import { chromium } from 'playwright';
import { readFileSync, writeFileSync, mkdirSync, existsSync } from 'node:fs';
import { createRequire } from 'node:module';
import { serve } from '../serve.mjs';

const require = createRequire(import.meta.url);
const AXE = readFileSync(require.resolve('axe-core/axe.min.js'), 'utf8');
const PORT = 4180, BASE = `http://localhost:${PORT}`;
const SHOTS = new URL('./screens/', import.meta.url).pathname;
mkdirSync(SHOTS, { recursive: true });

// Platform-specific labels; everything else is shared.
const P = {
  ios: { create: 'Add task', pick: /Pick a Date/, pickDone: 'Done', pickPrev: 'Previous month', day: '[data-layer="picker"] [data-day]',
    back: 'Back to Today', deleteConfirm: 'Delete', saveEdit: 'Save', other: 'android' },
  android: { create: 'Create', pick: /Pick a date/, pickDone: 'OK', pickPrev: null, day: '.m3-datepicker-day[role="option"]',
    back: 'Back', deleteConfirm: 'Delete', saveEdit: 'Save', other: 'ios' }
};

const results = [];
let failed = 0;
async function test(name, fn) {
  if (typeof ONLY !== 'undefined' && ONLY && !ONLY.test(name)) return;
  const t0 = Date.now();
  try { await fn(); results.push({ name, ok: true, ms: Date.now() - t0 }); console.log('  ✓', name); }
  catch (e) { failed++; results.push({ name, ok: false, error: String(e.message || e).split('\n')[0] }); console.log('  ✗', name, '\n     ', String(e.message || e).split('\n')[0]); }
}
function assert(cond, msg) { if (!cond) throw new Error(msg); }

const server = await serve(PORT);
const browser = await chromium.launch();
const ONLY = process.env.ONLY ? new RegExp(process.env.ONLY) : null;
const axeFindings = [];

async function newPage(opts = {}) {
  const ctx = await browser.newContext({ viewport: { width: 1440, height: 1000 }, ...opts });
  const page = await ctx.newPage();
  page.problems = [];
  page.on('pageerror', e => page.problems.push('pageerror: ' + e.message));
  page.on('console', m => { if (m.type() === 'error' && !/Failed to load resource/.test(m.text())) page.problems.push('console: ' + m.text()); });
  page.on('response', r => { if (r.status() >= 400) page.problems.push(r.status() + ' ' + r.url()); });
  page.on('request', r => { if (!r.url().startsWith(BASE)) page.problems.push('external request: ' + r.url()); });
  return { ctx, page };
}
async function start(page, plat, query = '') {
  await page.goto(`${BASE}/${plat}/${query}`);
  await page.waitForSelector('[data-layer]', { state: 'attached' });
  await page.waitForTimeout(600);
  const gs = page.getByRole('button', { name: /get started/i });
  if (await gs.isVisible().catch(() => false)) { await gs.click(); await page.waitForTimeout(400); }
}
// modal: a dialog or menu is open, so everything behind it is inert by design. Three best-practice rules are
// skipped in that state: two expect a page-level <main> and <h1> to be reachable, and "region" flags popup
// menus, which sit outside landmarks in the ARIA menu pattern. Every WCAG rule still runs.
async function axe(page, label, modal = false) {
  await page.addScriptTag({ content: AXE });
  const r = await page.evaluate(async (modal) => {
    const rules = modal ? { 'landmark-one-main': { enabled: false }, 'page-has-heading-one': { enabled: false }, region: { enabled: false } } : {};
    const res = await window.axe.run(document, { runOnly: ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa', 'best-practice'], rules });
    return { v: res.violations.map(v => ({ id: v.id, impact: v.impact, n: v.nodes.length, sample: v.nodes[0] && v.nodes[0].target.join(' ') })),
      inc: res.incomplete.map(v => ({ id: v.id, n: v.nodes.length })) };
  }, modal);
  axeFindings.push({ label, violations: r.v, needsReview: r.inc });
  assert(!r.v.length, 'axe: ' + r.v.map(v => `${v.id} (${v.n}) at ${v.sample}`).join('; '));
}
const taskRow = (page, title) => page.locator('[data-open]', { hasText: title });
const noProblems = page => assert(!page.problems.length, page.problems.slice(0, 3).join(' | '));

for (const plat of ['ios', 'android']) {
  const L = P[plat];
  console.log(`\n${plat.toUpperCase()}`);

  await test(`${plat}: first visit shows Welcome, loads with no errors or third-party requests`, async () => {
    const { ctx, page } = await newPage();
    await page.goto(`${BASE}/${plat}/`); await page.waitForTimeout(900);
    assert(await page.locator('[data-layer="welcome"]').isVisible(), 'welcome not visible');
    await axe(page, `${plat} welcome`);
    await page.screenshot({ path: `${SHOTS}${plat}-welcome-desktop.png` });
    await page.getByRole('button', { name: /get started/i }).click(); await page.waitForTimeout(500);
    const rows = await page.locator('[data-open]').count();
    assert(rows === 8, 'expected the 8 sample tasks, got ' + rows);
    noProblems(page); await ctx.close();
  });

  await test(`${plat}: create a task (validation, then success, then saved across reload)`, async () => {
    const { ctx, page } = await newPage(); await start(page, plat);
    await page.locator('[data-fab] button').click(); await page.waitForTimeout(500);
    await page.getByRole('button', { name: L.create }).click(); await page.waitForTimeout(300);
    assert(await page.getByText('Enter a title for this task').isVisible(), 'no title error');
    assert(await page.evaluate(() => document.activeElement.id) === 'in-title', 'focus not moved to the title field');
    await axe(page, `${plat} new task with error`, true);
    await page.locator('[data-layer="sheet"] #in-title').fill('Water the plants');
    await page.getByRole('button', { name: L.create }).click(); await page.waitForTimeout(1200);
    assert(await taskRow(page, 'Water the plants').count() === 1, 'task not in list');
    await page.reload(); await page.waitForTimeout(900);
    assert(await taskRow(page, 'Water the plants').count() === 1, 'task not saved across reload');
    noProblems(page); await ctx.close();
  });

  await test(`${plat}: pick a future due date with the keyboard; past dates are refused`, async () => {
    const { ctx, page } = await newPage(); await start(page, plat);
    await page.locator('[data-fab] button').click(); await page.waitForTimeout(500);
    await page.locator('[data-layer="sheet"] #in-title').fill('Dated task');
    await page.getByRole('button', { name: L.pick }).click(); await page.waitForTimeout(500);
    await axe(page, `${plat} date picker`, true);
    await page.keyboard.press('ArrowDown'); await page.waitForTimeout(200); // one week later
    await page.keyboard.press('Enter'); await page.waitForTimeout(150);
    await page.getByRole('button', { name: L.pickDone, exact: true }).click(); await page.waitForTimeout(300);
    const week = new Date(); week.setDate(week.getDate() + 7);
    const label = week.toLocaleDateString('en-US', { weekday: 'short', month: 'short', day: 'numeric' }).replace(/,/, ',');
    assert(await page.locator('[data-layer="sheet"]').getByText(new RegExp(label.split(', ')[1])).count() > 0, 'picked date not shown: ' + label);
    // past date
    await page.getByRole('button', { name: new RegExp(label.split(', ')[1]) }).first().click(); await page.waitForTimeout(400);
    if (L.pickPrev) await page.getByRole('button', { name: L.pickPrev }).click();
    else await page.locator('.m3-datepicker-nav .m3-iconbtn').first().click();
    await page.waitForTimeout(300);
    await page.locator(L.day).first().click(); await page.waitForTimeout(150);
    await page.getByRole('button', { name: L.pickDone, exact: true }).click(); await page.waitForTimeout(300);
    assert(await page.getByText('Choose today or a later date').isVisible(), 'no past-date error');
    await page.getByRole('button', { name: L.create }).click(); await page.waitForTimeout(900);
    assert(await page.locator('[data-layer="sheet"]').count() === 1, 'sheet closed despite past date');
    noProblems(page); await ctx.close();
  });

  await test(`${plat}: open details, edit the title, saved across reload`, async () => {
    const { ctx, page } = await newPage(); await start(page, plat);
    await taskRow(page, 'Renew car registration').click(); await page.waitForTimeout(500);
    assert(await page.evaluate(() => !!document.activeElement.dataset.detailHeading), 'focus not on the details heading');
    await axe(page, `${plat} details`);
    await page.getByRole('button', { name: 'Edit task' }).click(); await page.waitForTimeout(600);
    await page.locator('[data-layer="edit"] #in-title').fill('Renew car registration online');
    await page.getByRole('button', { name: L.saveEdit, exact: true }).click(); await page.waitForTimeout(600);
    assert((await page.locator('[data-detail-heading]').innerText()).includes('online'), 'title not updated');
    await page.reload(); await page.waitForTimeout(900);
    assert(await taskRow(page, 'Renew car registration online').count() === 1, 'edit not saved');
    noProblems(page); await ctx.close();
  });

  await test(`${plat}: discarding unsaved edits asks first; Escape keeps editing`, async () => {
    const { ctx, page } = await newPage(); await start(page, plat);
    await page.locator('[data-fab] button').click(); await page.waitForTimeout(500);
    await page.locator('[data-layer="sheet"] #in-title').fill('Half-written');
    await page.keyboard.press('Escape'); await page.waitForTimeout(300);
    assert(await page.locator('[role="alertdialog"]').isVisible(), 'no discard confirmation');
    await axe(page, `${plat} discard dialog`, true);
    await page.keyboard.press('Escape'); await page.waitForTimeout(300);
    assert(await page.locator('[data-layer="sheet"] #in-title').inputValue() === 'Half-written', 'text lost');
    noProblems(page); await ctx.close();
  });

  await test(`${plat}: complete with Undo; completion saved`, async () => {
    const { ctx, page } = await newPage(); await start(page, plat);
    await page.getByLabel('Complete task: Review pull request #482').check(); await page.waitForTimeout(400);
    assert(await page.getByRole('button', { name: 'Undo' }).isVisible(), 'no Undo');
    await axe(page, `${plat} toast`);
    await page.getByRole('button', { name: 'Undo' }).click(); await page.waitForTimeout(300);
    assert(!(await page.getByLabel(/task: Review pull request #482/).isChecked()), 'undo failed');
    await page.getByLabel('Complete task: Review pull request #482').check(); await page.waitForTimeout(1300);
    await page.reload(); await page.waitForTimeout(900);
    assert(await page.getByLabel(/task: Review pull request #482/).isChecked(), 'completion not saved');
    noProblems(page); await ctx.close();
  });

  await test(`${plat}: filters show the right tasks`, async () => {
    const { ctx, page } = await newPage(); await start(page, plat);
    await page.getByRole('button', { name: 'Completed', exact: true }).first().click(); await page.waitForTimeout(300);
    assert(await page.locator('[data-open]').count() === 2, 'Completed filter should show 2');
    await page.getByRole('button', { name: 'Active', exact: true }).click(); await page.waitForTimeout(300);
    assert(await page.locator('[data-open]').count() === 6, 'Active filter should show 6');
    noProblems(page); await ctx.close();
  });

  await test(`${plat}: delete asks first, Undo restores it`, async () => {
    const { ctx, page } = await newPage(); await start(page, plat);
    await taskRow(page, 'Book dentist appointment').click(); await page.waitForTimeout(500);
    await page.getByRole('button', { name: 'Delete task' }).click(); await page.waitForTimeout(400);
    await axe(page, `${plat} delete alert`, true);
    await page.getByRole('button', { name: L.deleteConfirm, exact: true }).click(); await page.waitForTimeout(500);
    assert(await taskRow(page, 'Book dentist appointment').count() === 0, 'not deleted');
    await page.getByRole('button', { name: 'Undo' }).click(); await page.waitForTimeout(400);
    assert(await taskRow(page, 'Book dentist appointment').count() === 1, 'undo did not restore');
    noProblems(page); await ctx.close();
  });

  await test(`${plat}: menu works by keyboard; Reset demo restores the first-visit state`, async () => {
    const { ctx, page } = await newPage(); await start(page, plat);
    await page.getByLabel('Complete task: Submit Q4 budget draft to Priya').check(); await page.waitForTimeout(1300);
    await page.getByRole('button', { name: 'More options' }).focus(); await page.keyboard.press('Enter'); await page.waitForTimeout(400);
    await axe(page, `${plat} menu`, true);
    await page.screenshot({ path: `${SHOTS}${plat}-menu.png` });
    await page.keyboard.press('Escape'); await page.waitForTimeout(300);
    assert(await page.evaluate(() => document.activeElement.getAttribute('aria-label')) === 'More options', 'focus not returned to the menu button');
    await page.getByRole('button', { name: 'More options' }).click(); await page.waitForTimeout(300);
    await page.getByRole(plat === 'android' ? 'menuitem' : 'button', { name: /reset demo/i }).click(); await page.waitForTimeout(400);
    await page.getByRole('button', { name: /^reset$/i }).click(); await page.waitForTimeout(700);
    assert(await page.locator('[data-layer="welcome"]').isVisible(), 'welcome not shown after reset');
    await page.getByRole('button', { name: /get started/i }).click(); await page.waitForTimeout(400);
    assert(!(await page.getByLabel(/task: Submit Q4 budget draft/).isChecked()), 'sample tasks not restored');
    noProblems(page); await ctx.close();
  });

  await test(`${plat}: switching platform goes to the other prototype`, async () => {
    const { ctx, page } = await newPage(); await start(page, plat);
    await page.getByRole('button', { name: 'More options' }).click(); await page.waitForTimeout(300);
    await page.getByRole(plat === 'android' ? 'menuitem' : 'button', { name: plat === 'android' ? /view ios version/i : /view android version/i }).click();
    await page.waitForURL(`**/${L.other}/`);
    noProblems(page); await ctx.close();
  });

  await test(`${plat}: dark theme is saved and passes axe`, async () => {
    const { ctx, page } = await newPage(); await start(page, plat);
    if (plat === 'ios') {
      await page.getByRole('button', { name: 'More options' }).click(); await page.waitForTimeout(300);
      await page.getByRole('radio', { name: /^Dark/ }).click();
    } else {
      await page.getByRole('button', { name: /^Theme:/ }).click(); await page.waitForTimeout(300);
      await page.getByRole('radio', { name: /^Dark/ }).check(); await page.waitForTimeout(200);
      await page.getByRole('button', { name: 'Done' }).click();
    }
    await page.waitForTimeout(400); await page.reload(); await page.waitForTimeout(900);
    const attr = await page.evaluate(() => document.documentElement.getAttribute('data-ios-pref') || document.documentElement.getAttribute('data-dt-pref'));
    assert(attr === 'dark', 'dark not saved: ' + attr);
    await axe(page, `${plat} today dark`);
    await page.screenshot({ path: `${SHOTS}${plat}-today-dark-desktop.png` });
    noProblems(page); await ctx.close();
  });

  for (const [w, h, label] of [[320, 568, '320 px (400% zoom equivalent)'], [390, 844, 'phone 390 px'], [844, 390, 'phone in landscape'], [640, 400, '200% zoom on a 1280 × 800 window']]) {
    await test(`${plat}: ${label}: full screen, no horizontal scrolling, passes axe`, async () => {
      const { ctx, page } = await newPage({ viewport: { width: w, height: h }, hasTouch: w < 600 || h < 500, isMobile: w < 600 || h < 500 });
      await start(page, plat);
      const over = await page.evaluate(() => document.documentElement.scrollWidth - window.innerWidth);
      assert(over <= 0, 'horizontal overflow ' + over + 'px');
      const frame = await page.evaluate(() => !!document.querySelector('nav[aria-label="Prototype"]'));
      assert(!frame, 'device frame shown at this size');
      await axe(page, `${plat} today ${w}x${h}`);
      await page.screenshot({ path: `${SHOTS}${plat}-today-${w}.png` });
      noProblems(page); await ctx.close();
    });
  }

  for (const [w, h] of [[390, 844], [1440, 900]]) {
    await test(`${plat}: ${w} px: focused controls are never fully hidden (WCAG 2.4.11), targets at least 24 px (WCAG 2.5.8)`, async () => {
      const { ctx, page } = await newPage({ viewport: { width: w, height: h } }); await start(page, plat);
      // Worst case: a toast is showing while the visitor tabs through the whole list.
      await page.getByLabel('Complete task: Review pull request #482').check(); await page.waitForTimeout(300);
      await page.evaluate(() => document.activeElement.blur());
      const hidden = [];
      for (let i = 0; i < 45; i++) {
        await page.keyboard.press('Tab'); await page.waitForTimeout(60);
        const r = await page.evaluate(() => {
          const el = document.activeElement; if (!el || el === document.body) return null;
          const b = el.getBoundingClientRect(), pts = [];
          for (const fx of [.1, .5, .9]) for (const fy of [.2, .5, .8]) pts.push([b.left + b.width * fx, b.top + b.height * fy]);
          const seen = pts.some(([x, y]) => { if (x < 0 || y < 0 || x > innerWidth || y > innerHeight) return false; const t = document.elementFromPoint(x, y); return t && (t === el || el.contains(t) || t.contains(el)); });
          return { name: el.getAttribute('aria-label') || el.textContent.trim().slice(0, 40), seen };
        });
        if (r && !r.seen) hidden.push(r.name);
      }
      assert(!hidden.length, 'focus hidden on: ' + hidden.join(', '));
      const small = await page.evaluate(() => [...document.querySelectorAll('button, a[href], input, [role="button"], [tabindex="0"]')].flatMap(el => {
        const r = el.getBoundingClientRect(); if (!r.width || !r.height || getComputedStyle(el).visibility === 'hidden' || el.closest('[aria-hidden="true"]')) return [];
        let tw = r.width, th = r.height; const l = el.tagName === 'INPUT' && el.closest('label');
        if (l) { const lr = l.getBoundingClientRect(); tw = Math.max(tw, lr.width); th = Math.max(th, lr.height); }
        return tw < 24 || th < 24 ? [`${(el.getAttribute('aria-label') || el.textContent).trim().slice(0, 30)} ${tw | 0}x${th | 0}`] : [];
      }));
      assert(!small.length, 'targets under 24 px: ' + small.join(', '));
      await ctx.close();
    });
  }

  await test(`${plat}: text spacing override (WCAG 1.4.12) causes no horizontal overflow`, async () => {
    const { ctx, page } = await newPage({ viewport: { width: 390, height: 844 } }); await start(page, plat);
    await page.addStyleTag({ content: '*{line-height:1.5!important;letter-spacing:.12em!important;word-spacing:.16em!important}p{margin-bottom:2em!important}' });
    await page.waitForTimeout(300);
    const over = await page.evaluate(() => document.documentElement.scrollWidth - window.innerWidth);
    assert(over <= 0, 'overflow ' + over);
    await page.screenshot({ path: `${SHOTS}${plat}-text-spacing.png` });
    await ctx.close();
  });

  await test(`${plat}: reduced motion: Tally animations do not run`, async () => {
    const { ctx, page } = await newPage({ reducedMotion: 'reduce' });
    await page.goto(`${BASE}/${plat}/`); await page.waitForTimeout(1500);
    const log = await page.evaluate(() => (window.TallyMotion && window.TallyMotion.log) || []);
    assert(log.length > 0 && log.every(e => !e.played), 'motion played: ' + JSON.stringify(log));
    await ctx.close();
  });

  await test(`${plat}: blocked storage: app still works and says changes won’t be saved`, async () => {
    const { ctx, page } = await newPage();
    await page.addInitScript(() => {
      const no = () => { throw new DOMException('blocked', 'SecurityError'); };
      Object.defineProperty(window, 'localStorage', { get: no });
    });
    await page.goto(`${BASE}/${plat}/`); await page.waitForTimeout(800);
    await page.getByRole('button', { name: /get started/i }).click(); await page.waitForTimeout(1200);
    assert(await page.locator('[data-open]').count() > 0, 'no tasks shown');
    assert(await page.getByText(/won’t be saved in this browser/).count() > 0, 'no notice about storage');
    await ctx.close();
  });

  await test(`${plat}: review states (?state=empty, error) render and pass axe`, async () => {
    const { ctx, page } = await newPage(); await start(page, plat, '?state=empty');
    await page.waitForTimeout(900);
    assert(await page.getByRole('heading', { name: /no tasks yet/i }).isVisible(), 'empty state missing');
    await axe(page, `${plat} empty state`);
    await page.goto(`${BASE}/${plat}/?state=error`); await page.waitForTimeout(1500);
    assert(await page.getByRole('button', { name: /try again/i }).isVisible(), 'error state missing');
    await axe(page, `${plat} error state`);
    await ctx.close();
  });
}

console.log('\nIOS ONLY');
await test('ios: swipe left reveals Delete; deleting offers Undo', async () => {
  const { ctx, page } = await newPage(); await start(page, 'ios');
  const row = page.locator('[data-swipe]').nth(0), box = await row.boundingBox();
  await page.mouse.move(box.x + box.width - 20, box.y + box.height / 2); await page.mouse.down();
  for (let i = 1; i <= 10; i++) await page.mouse.move(box.x + box.width - 20 - i * 10, box.y + box.height / 2);
  await page.mouse.up(); await page.waitForTimeout(400);
  const del = page.locator('[data-row] > button[aria-hidden="false"]');
  assert(await del.count() === 1, 'Delete not revealed');
  await del.click(); await page.waitForTimeout(400);
  assert(await page.getByRole('button', { name: 'Undo' }).isVisible(), 'no Undo after swipe delete');
  noProblems(page); await ctx.close();
});

await test('ios: swipe regression: stays aligned when re-swiped, Delete grows with an over-drag, Undo restores the row at rest', async () => {
  const { ctx, page } = await newPage({ viewport: { width: 390, height: 844 }, hasTouch: true, isMobile: true }); await start(page, 'ios');
  const title = (await page.locator('[data-swipe]').nth(1).locator('.t-body').first().textContent()).trim();
  const st = () => page.evaluate(t => {
    const r = [...document.querySelectorAll('[data-swipe]')].find(x => x.textContent.includes(t)); if (!r) return { gone: true };
    const li = r.parentElement, b = li.querySelector(':scope > button'), rr = r.getBoundingClientRect(), br = b.getBoundingClientRect(), lr = li.getBoundingClientRect();
    return { tx: Math.round(rr.left - lr.left), w: Math.round(br.width), gap: Math.round(br.left - rr.right), open: b.getAttribute('aria-hidden') === 'false',
      pressed: getComputedStyle(r.querySelector('.row-btn')).backgroundColor, hScroll: document.scrollingElement.scrollWidth > innerWidth };
  }, title);
  const box = await page.locator('[data-swipe]').nth(1).boundingBox(), y = box.y + box.height / 2, right = box.x + box.width - 20, mid = box.x + 120;
  const drag = async (from, to, release = true) => { await page.mouse.move(from, y); await page.mouse.down(); for (let i = 1; i <= 14; i++) await page.mouse.move(from + (to - from) * i / 14, y); if (release) { await page.mouse.up(); await page.waitForTimeout(450); } };
  await drag(right, right - 110); let s = await st(); assert(s.tx === -88 && s.open && s.gap === 0, 'open: ' + JSON.stringify(s));
  await drag(mid, mid - 25); s = await st(); assert(s.tx === -88 && s.open, 're-swiped open row drawn closed: ' + JSON.stringify(s));
  await drag(mid, mid + 80); s = await st(); assert(s.tx === 0 && !s.open, 'drag right should close: ' + JSON.stringify(s));
  await drag(right, right - 200, false); s = await st();
  assert(s.tx === -200 && s.w === 200 && s.gap === 0, 'over-drag leaves a gap: ' + JSON.stringify(s));
  assert(/rgba\(0, 0, 0, 0\)|transparent/.test(s.pressed), 'pressed highlight shown while dragging: ' + s.pressed);
  assert(!s.hScroll, 'horizontal page scroll during swipe');
  for (let i = 1; i <= 10; i++) await page.mouse.move(right - 200 + 17 * i, y); await page.mouse.up(); await page.waitForTimeout(450);
  s = await st(); assert(s.tx === 0 && !s.open && s.w === 88, 'cancelled drag should rest closed: ' + JSON.stringify(s));
  await drag(right, right - 300); s = await st(); assert(s.gone, 'full swipe should delete');
  await page.getByRole('button', { name: 'Undo' }).click(); await page.waitForTimeout(500);
  s = await st(); assert(!s.gone && s.tx === 0 && !s.open && s.w === 88, 'restored row not at rest: ' + JSON.stringify(s));
  noProblems(page); await ctx.close();
});

await test('ios: swipe shows the Delete label only when the whole word fits', async () => {
  const { ctx, page } = await newPage({ viewport: { width: 390, height: 844 }, hasTouch: true, isMobile: true }); await start(page, 'ios');
  const row = page.locator('[data-swipe]').nth(1), b = await row.boundingBox(), y = b.y + b.height / 2, x = b.x + b.width - 20;
  const lab = () => page.evaluate(() => {
    const li = document.querySelectorAll('[data-swipe]')[1].parentElement, r = li.querySelector('[data-swipe]').getBoundingClientRect(), l = li.querySelector('[data-del-label]'), lr = l.getBoundingClientRect();
    return { op: Number(getComputedStyle(l).opacity), inside: lr.left >= r.right - 0.5 && lr.right <= li.getBoundingClientRect().right + 0.5 };
  });
  await page.mouse.move(x, y); await page.mouse.down();
  for (let i = 1; i <= 6; i++) await page.mouse.move(x - 44 * i / 6, y); await page.waitForTimeout(250);
  let s = await lab(); assert(s.op < 0.05, `label visible at 44 px (opacity ${s.op})`);
  for (let i = 1; i <= 6; i++) await page.mouse.move(x - 44 - 44 * i / 6, y); await page.waitForTimeout(250);
  s = await lab(); assert(s.op > 0.9 && s.inside, `label at 88 px: ${JSON.stringify(s)}`);
  await page.mouse.up(); await page.waitForTimeout(500);
  s = await lab(); assert(s.op > 0.9 && s.inside, `label when open: ${JSON.stringify(s)}`);
  await ctx.close();
});

for (const rm of ['no-preference', 'reduce']) {
  await test(`ios: full swipe snaps the red action across the row and back (reduced motion: ${rm})`, async () => {
    const { ctx, page } = await newPage({ viewport: { width: 390, height: 844 }, hasTouch: true, isMobile: true, reducedMotion: rm }); await start(page, 'ios');
    const T = (await page.locator('[data-swipe]').nth(1).locator('.t-body').first().textContent()).trim();
    const st = () => page.evaluate(t => {
      const r = [...document.querySelectorAll('[data-swipe]')].find(x => x.textContent.includes(t)); if (!r) return { gone: true };
      const li = r.parentElement, b = li.querySelector(':scope > button'), lab = b.querySelector('[data-del-label]'), lr = li.getBoundingClientRect();
      return { w: Math.round(lr.width), tx: Math.round(r.getBoundingClientRect().left - lr.left), actionW: Math.round(b.getBoundingClientRect().width), full: b.hasAttribute('data-full'),
        labelLeft: Math.round(lab.getBoundingClientRect().left - lr.left), labelOp: Number(getComputedStyle(lab).opacity), open: b.getAttribute('aria-hidden') === 'false' };
    }, T);
    const box = await page.locator('[data-swipe]').nth(1).boundingBox(), y = box.y + box.height / 2, x = box.x + box.width - 20;
    const to = async (d, from = x) => { for (let i = 1; i <= 6; i++) await page.mouse.move(from - d * i / 6, y); };
    await page.mouse.move(x, y); await page.mouse.down(); await to(box.width * 0.7); await page.waitForTimeout(rm === 'reduce' ? 40 : 300);
    let s = await st();
    assert(s.full && s.tx === -s.w && s.actionW === s.w, 'past the threshold the action should fill the row: ' + JSON.stringify(s));
    assert(s.labelLeft <= 30 && s.labelOp > 0.9, 'label should sit at the leading end: ' + JSON.stringify(s));
    await to(box.width * 0.4); await page.waitForTimeout(rm === 'reduce' ? 40 : 300);
    s = await st(); const back = Math.round(box.width * 0.4);
    assert(!s.full && Math.abs(s.tx + back) <= 2 && Math.abs(s.actionW - back) <= 2, 'moving back should cancel the full state: ' + JSON.stringify(s));
    await page.mouse.up(); await page.waitForTimeout(500);
    s = await st(); assert(!s.gone && s.open && s.tx === -88, 'release below the threshold should open, not delete: ' + JSON.stringify(s));
    await page.mouse.move(x - 100, y); await page.mouse.down(); await to(box.width * 0.6, x - 100); await page.waitForTimeout(300); await page.mouse.up(); await page.waitForTimeout(500);
    s = await st(); assert(s.gone, 'release past the threshold should delete');
    await page.getByRole('button', { name: 'Undo' }).click(); await page.waitForTimeout(500);
    s = await st(); assert(!s.gone && s.tx === 0 && !s.open && s.actionW === 88 && !s.full, 'Undo should restore the row at rest: ' + JSON.stringify(s));
    noProblems(page); await ctx.close();
  });
}
await test('ios: an open swipe closes on scroll and on taps outside its row, without blocking other controls', async () => {
  const { ctx, page } = await newPage({ viewport: { width: 390, height: 844 }, hasTouch: true, isMobile: true }); await start(page, 'ios');
  const row = page.locator('[data-swipe]').nth(1);
  const openRow = async () => { const b = await row.boundingBox(), y = b.y + b.height / 2, x = b.x + b.width - 20; await page.mouse.move(x, y); await page.mouse.down(); for (let i = 1; i <= 8; i++) await page.mouse.move(x - 15 * i, y); await page.mouse.up(); await page.waitForTimeout(450); };
  const isOpen = () => page.locator('[data-row] > button[aria-hidden="false"]').count().then(n => n === 1);
  await openRow(); assert(await isOpen(), 'row did not open');
  await page.evaluate(() => { document.querySelector('main').scrollTop += 60; }); await page.waitForTimeout(300);
  assert(!(await isOpen()), 'scrolling the list should close the open row');
  await page.evaluate(() => { document.querySelector('main').scrollTop = 0; }); await page.waitForTimeout(300);
  await openRow(); await page.getByRole('heading', { name: 'Today', level: 1 }).click(); await page.waitForTimeout(400);
  assert(!(await isOpen()), 'a tap outside the rows should close the open row');
  await openRow(); await page.locator('[data-open]').nth(3).click(); await page.waitForTimeout(500);
  assert(!(await isOpen()), 'a tap on another row should close the open row');
  assert(!(await page.locator('[data-detail-heading]').isVisible()), 'that tap should only close the row, not open details');
  await openRow(); await page.locator('[data-fab] button').click(); await page.waitForTimeout(700);
  assert(!(await isOpen()) && await page.locator('[data-layer="sheet"] #in-title').isVisible(), 'New Task should still open while closing the row');
  await page.keyboard.press('Escape'); await page.waitForTimeout(500);
  await page.locator('[data-open]').nth(3).click(); await page.waitForTimeout(600);
  assert(await page.locator('[data-detail-heading]').isVisible(), 'with no open row, a tap opens details as usual');
  noProblems(page); await ctx.close();
});

// ANDROID MATERIAL 3 REFINEMENTS: keyboard, Back (close requests), drag handle, collapsing top app bar.
// A close request (Android Back) is emulated with Esc while focus is outside the app's own key handling: Chromium
// delivers both to CloseWatcher. Real Android Back gestures can only be confirmed on a device.
const closeRequest = async page => { await page.evaluate(() => document.activeElement && document.activeElement.blur()); await page.keyboard.press('Escape'); await page.waitForTimeout(450); };
const openAndroid = async (vp, extra = {}) => { const r = await newPage({ viewport: vp, hasTouch: true, isMobile: vp.width < 600, ...extra }); await start(r.page, 'android'); return r; };

await test('android: keyboard: page resizes with the on-screen keyboard; the sheet fits, the field being typed in stays visible, Create stays reachable', async () => {
  for (const [w, h, kh, rm] of [[390, 844, 460], [320, 568, 300], [844, 390, 200], [844, 390, 200, 'reduce']]) {
    const { ctx, page } = await openAndroid({ width: w, height: h }, rm ? { reducedMotion: rm } : {});
    const meta = await page.evaluate(() => document.querySelector('meta[name=viewport]').content);
    assert(/interactive-widget=resizes-content/.test(meta), 'viewport meta: ' + meta);
    await page.locator('[data-fab] button').click(); await page.waitForTimeout(700);
    await page.locator('#in-title').fill('Water the plants'); await page.locator('#in-notes').focus();
    await page.setViewportSize({ width: w, height: kh }); await page.waitForTimeout(500);
    const g = await page.evaluate(() => { const s = document.querySelector('.m3-bottomsheet'), sr = s.getBoundingClientRect(), n = document.activeElement.getBoundingClientRect();
      return { bottom: sr.bottom, top: sr.top, vh: innerHeight, fTop: n.top, fBottom: n.bottom, focus: document.activeElement.id, scrolls: s.scrollHeight > s.clientHeight }; });
    assert(g.bottom <= g.vh + 1 && g.top >= 0, `${w}x${h}: sheet outside the shrunken window ` + JSON.stringify(g));
    assert(g.focus === 'in-notes' && g.fTop >= g.top - 1 && g.fTop < g.bottom, `${w}x${h}: focused field not visible ` + JSON.stringify(g));
    const create = page.locator('[data-layer="sheet"]').getByRole('button', { name: 'Create', exact: true });
    await create.scrollIntoViewIfNeeded(); assert(await create.isVisible(), `${w}x${h}: Create not reachable`);
    await create.click(); await page.waitForTimeout(1300);
    assert(!(await page.locator('[data-layer="sheet"]').count()) && await taskRow(page, 'Water the plants').count() === 1, `${w}x${h}: task not created`);
    noProblems(page); await ctx.close();
  }
});

await test('android: Back closes the topmost layer first, keeps unsaved-change confirmation, adds no history entries', async () => {
  const { ctx, page } = await openAndroid({ width: 390, height: 844 });
  const hist = await page.evaluate(() => history.length), url = page.url();
  await taskRow(page, 'Renew car registration').click(); await page.waitForTimeout(600);
  await page.getByRole('button', { name: 'Delete task' }).click(); await page.waitForTimeout(500);
  await closeRequest(page);
  assert(!(await page.locator('[data-layer="dialog"]').count()) && await page.locator('[data-detail-heading]').isVisible(), 'Back should close the dialog only');
  await closeRequest(page);
  assert(await page.locator('[data-fab] button').isVisible(), 'Back should return from details to Today');
  await page.getByRole('button', { name: 'More options' }).click(); await page.waitForTimeout(400);
  await closeRequest(page); assert(!(await page.locator('[data-layer="menu"]').count()), 'Back should close the menu');
  await page.locator('[data-fab] button').click(); await page.waitForTimeout(700);
  await page.keyboard.type('Call the bank');
  await page.getByRole('button', { name: /Pick a date/ }).click(); await page.waitForTimeout(600);
  await closeRequest(page);
  assert(!(await page.locator('[data-layer="picker"]').count()) && await page.locator('[data-layer="sheet"]').count() === 1, 'Back should close the picker only');
  await closeRequest(page);
  assert(await page.locator('[data-layer="dialog"]').getByText('Discard new task?').isVisible(), 'unsaved text should ask before discarding');
  await closeRequest(page);
  assert(!(await page.locator('[data-layer="dialog"]').count()) && await page.locator('#in-title').inputValue() === 'Call the bank', 'Back on the confirmation should keep editing');
  await page.locator('#in-title').focus(); await page.keyboard.press('Escape'); await page.waitForTimeout(450);
  assert(await page.locator('[data-layer="dialog"]').count() === 1 && await page.locator('[data-layer="sheet"]').count() === 1, 'Esc inside the app should still close one layer at a time');
  await page.locator('[data-layer="dialog"]').getByRole('button', { name: 'Discard' }).click(); await page.waitForTimeout(500);
  await closeRequest(page);
  assert(await page.locator('[data-fab] button').isVisible() && page.url() === url, 'with nothing open, the app should not act on Back');
  assert(await page.evaluate(() => history.length) === hist, 'history entries were added');
  noProblems(page); await ctx.close();
});

await test('android: Back inside a cross-origin iframe (as in a Framer embed) closes the prototype layer, not the host page', async () => {
  const { ctx, page } = await newPage({ viewport: { width: 600, height: 900 } });
  await page.goto(BASE.replace('localhost', '127.0.0.1') + '/');
  await page.evaluate(src => { document.body.innerHTML = `<iframe title="Daily Tasks" src="${src}" style="width:390px;height:844px;border:0"></iframe>`; }, BASE + '/android/');
  await page.waitForTimeout(1500);
  const f = page.frameLocator('iframe');
  const gs = f.getByRole('button', { name: /get started/i }); if (await gs.isVisible().catch(() => false)) { await gs.click(); await page.waitForTimeout(400); }
  const hostUrl = page.url();
  await f.locator('[data-open]').first().click(); await page.waitForTimeout(600);
  const frame = page.frames().find(fr => fr.url().includes('/android/'));
  await frame.evaluate(() => document.activeElement && document.activeElement.blur()); await page.keyboard.press('Escape'); await page.waitForTimeout(500);
  assert(await f.locator('[data-fab] button').isVisible(), 'Back in the iframe should return to Today');
  assert(page.url() === hostUrl, 'host page navigated');
  await ctx.close();
});

for (const rm of ['no-preference', 'reduce']) {
  await test(`android: bottom sheet drag handle: drag down to dismiss, short drags settle back, form drags never dismiss (reduced motion: ${rm})`, async () => {
    const { ctx, page } = await openAndroid({ width: 390, height: 844 }, { reducedMotion: rm });
    const sheetOpen = () => page.locator('[data-layer="sheet"]').count().then(n => n === 1);
    const drag = async (sel, dist, steps = 10, pause = 120) => { const b = await page.locator(sel).boundingBox(), x = b.x + b.width / 2, y = b.y + Math.min(24, b.height / 2);
      await page.mouse.move(x, y); await page.mouse.down(); for (let i = 1; i <= steps; i++) await page.mouse.move(x, y + dist * i / steps); await page.waitForTimeout(pause); await page.mouse.up(); await page.waitForTimeout(rm === 'reduce' ? 120 : 500); };
    await page.locator('[data-fab] button').click(); await page.waitForTimeout(700);
    await drag('.m3-bottomsheet-handle', 80);
    assert(await sheetOpen(), 'a short drag should settle back');
    assert(await page.evaluate(() => getComputedStyle(document.querySelector('[data-sheet-panel]')).transform) === 'none', 'sheet should settle back in place');
    assert(await page.evaluate(() => document.activeElement.id) === 'in-title', 'dragging the handle should not move focus (keyboard stays up)');
    await drag('[data-layer="sheet"] [data-field="notes"]', 300); assert(await sheetOpen(), 'dragging inside the form must not dismiss');
    await drag('.m3-bottomsheet-handle', 250);
    assert(!(await sheetOpen()), 'a long drag should dismiss'); assert(await page.evaluate(() => !!document.activeElement.closest('[data-fab]')), 'focus should return to the New task button');
    await page.locator('[data-fab] button').click(); await page.waitForTimeout(700);
    await drag('.m3-bottomsheet-handle', 60, 3, 0); assert(!(await sheetOpen()), 'a quick downward flick should dismiss');
    await page.locator('[data-fab] button').click(); await page.waitForTimeout(700); await page.keyboard.type('Draft text');
    await drag('.m3-bottomsheet-handle', 300);
    assert(await sheetOpen() && await page.locator('[data-layer="dialog"]').getByText('Discard new task?').isVisible(), 'unsaved text should ask before discarding');
    assert(await page.evaluate(() => getComputedStyle(document.querySelector('[data-sheet-panel]')).transform) === 'none', 'sheet should return in place behind the confirmation');
    noProblems(page); await ctx.close();
  });
}

await test('android: drag handle meets 3:1 non-text contrast in light and dark', async () => {
  for (const scheme of ['light', 'dark']) {
    const { ctx, page } = await openAndroid({ width: 390, height: 844 }, { colorScheme: scheme });
    await page.locator('[data-fab] button').click(); await page.waitForTimeout(700);
    const ratio = await page.evaluate(() => {
      const rgb = c => c.match(/[\d.]+/g).slice(0, 4).map(Number), lum = ([r, g, b]) => [r, g, b].map(v => { v /= 255; return v <= .04045 ? v / 12.92 : ((v + .055) / 1.055) ** 2.4; }).reduce((a, v, i) => a + v * [.2126, .7152, .0722][i], 0);
      const h = document.querySelector('.m3-bottomsheet-handle span'), cs = getComputedStyle(h), fg = rgb(cs.backgroundColor), bg = rgb(getComputedStyle(document.querySelector('.m3-bottomsheet')).backgroundColor);
      const a = (fg[3] ?? 1) * Number(cs.opacity), mix = fg.slice(0, 3).map((v, i) => v * a + bg[i] * (1 - a)), [L1, L2] = [lum(mix), lum(bg)].sort((x, y) => y - x);
      return (L1 + .05) / (L2 + .05);
    });
    assert(ratio >= 3, `${scheme}: handle contrast ${ratio.toFixed(2)}:1`);
    await ctx.close();
  }
});

for (const [w, h] of [[390, 844], [844, 390], [320, 568]]) {
  await test(`android: ${w} × ${h}: large top app bar collapses on scroll with no layout jump; filters stay pinned; focus stays clear`, async () => {
    const { ctx, page } = await openAndroid({ width: w, height: h });
    const g = () => page.evaluate(() => { const ov = document.querySelector('[data-appbar-overlay]'), hd = ov.querySelector('.m3-topbar'), m = document.querySelector('main'), sec = ov.querySelector('section'), li = m.querySelector('li');
      return { st: m.scrollTop, hd: hd.getBoundingClientRect().height, row: hd.querySelector('.m3-topbar-row').offsetHeight, big: hd.querySelector('.m3-topbar-big').offsetHeight, secTop: sec.getBoundingClientRect().top, secBot: sec.getBoundingClientRect().bottom, li: li.getBoundingClientRect().top, small: +getComputedStyle(document.querySelector('[data-appbar-small]')).opacity }; });
    const g0 = await g(); assert(g0.small === 0 && Math.abs(g0.hd - g0.row - g0.big) < 1, 'expanded at rest: ' + JSON.stringify(g0));
    for (const st of [10, 30, 60, 90, 140]) {
      await page.evaluate(v => { document.querySelector('main').scrollTop = v; }, st); await page.waitForTimeout(80);
      const s = await g(), c = Math.min(s.st, s.big);
      assert(Math.abs((g0.li - s.li) - s.st) < 1, `list moved ${g0.li - s.li} for a ${s.st}px scroll (layout jump)`);
      assert(Math.abs(s.hd - (s.row + s.big - c)) < 1 && Math.abs(s.secTop - (s.row + s.big - c)) < 1, 'header/filters out of step: ' + JSON.stringify(s));
    }
    const s = await g(); assert(s.secTop === s.row && s.small === 1, 'collapsed: filters pinned under the row, small title shown ' + JSON.stringify(s));
    assert(await page.getByRole('heading', { name: 'Today', level: 1 }).count() === 1, 'one Today heading');
    await axe(page, `android ${w}x${h} app bar collapsed`);
    await page.evaluate(() => { document.querySelector('main').scrollTop = 0; }); await page.waitForTimeout(80);
    const back = await g(); assert(Math.abs(back.hd - g0.hd) < 1 && back.small === 0, 'expands again at the top');
    // Tab through the list from the top: every focused control must be at least partly visible.
    await page.locator('.m3-chip').last().focus(); const hidden = [];
    for (let i = 0; i < 30; i++) {
      await page.keyboard.press('Tab'); await page.waitForTimeout(50);
      const r = await page.evaluate(() => { const el = document.activeElement; if (!el || !el.closest('main')) return null; const b = el.getBoundingClientRect();
        const seen = [.2, .5, .8].some(fy => [.1, .5, .9].some(fx => { const x = b.left + b.width * fx, y = b.top + b.height * fy; if (y < 0 || y > innerHeight) return false; const t = document.elementFromPoint(x, y); return t && (t === el || el.contains(t) || t.contains(el)); }));
        return { name: (el.getAttribute('aria-label') || el.textContent).trim().slice(0, 30), seen }; });
      if (r && !r.seen) hidden.push(r.name);
    }
    assert(!hidden.length, 'focus hidden under the pinned bar: ' + hidden.join(', '));
    noProblems(page); await ctx.close();
  });
}

await test('ios: swipe follows the pointer 1:1 in the scaled desktop frame and on phones; thresholds unchanged', async () => {
  for (const vp of [{ width: 1536, height: 730 }, { width: 1440, height: 900 }, { width: 390, height: 844 }]) {
    const { ctx, page } = await newPage({ viewport: vp, hasTouch: vp.width < 600, isMobile: vp.width < 600 }); await start(page, 'ios');
    const row = page.locator('[data-swipe]').nth(1), b = await row.boundingBox(), y = b.y + b.height / 2, x = b.x + b.width - 12;
    const z = await row.evaluate(el => el.getBoundingClientRect().width / el.offsetWidth);
    const at = async d => { for (let i = 1; i <= 8; i++) await page.mouse.move(x - d * i / 8, y); await page.waitForTimeout(260); return Math.round(b.x - (await row.boundingBox()).x); };
    await page.mouse.move(x, y); await page.mouse.down();
    const moved = await at(60); assert(Math.abs(moved - 60) <= 1, `${vp.width}x${vp.height} (zoom ${z.toFixed(3)}): 60 px of pointer moved the row ${moved} px`);
    const full = await at(b.width * 0.65);
    assert(await page.locator('[data-row] > button[data-full]').count() === 1 && Math.abs(full - b.width) <= 1, `${vp.width}x${vp.height}: past 60% of the row should show the full swipe (${full})`);
    await at(70); await page.mouse.up(); await page.waitForTimeout(500);
    const open = Math.round(b.x - (await row.boundingBox()).x);
    assert(await page.locator('[data-row] > button[aria-hidden="false"]').count() === 1 && Math.abs(open - 88 * z) <= 1, `${vp.width}x${vp.height}: release at 70 px should open to the 88 px action (${open})`);
    noProblems(page); await ctx.close();
  }
});

await test('desktop presentation: the Android device frame appears at the same window sizes as the iOS frame, at the same height and centred', async () => {
  for (const [w, h] of [[1536, 730], [1440, 900], [1280, 720], [1920, 1080], [1366, 657]]) {
    const g = {};
    for (const plat of ['ios', 'android']) {
      const { ctx, page } = await newPage({ viewport: { width: w, height: h } }); await start(page, plat);
      g[plat] = await page.evaluate(() => { const s = document.querySelector('[data-dt-screen],[data-ios-screen]'), r = s.getBoundingClientRect(); return { framed: getComputedStyle(s).boxShadow !== 'none', h: Math.round(r.height), cx: Math.round(r.x + r.width / 2) }; });
      noProblems(page); await ctx.close();
    }
    assert(g.ios.framed === g.android.framed && Math.abs(g.ios.h - g.android.h) <= 1 && Math.abs(g.ios.cx - g.android.cx) <= 1, `${w}x${h}: ` + JSON.stringify(g));
  }
});

// UAT CORRECTIVE CYCLE (23 Nov 2026): one targeted test per confirmed defect, D-01 to D-12.
console.log('\nUAT DEFECTS');
const openMenuItem = async (page, plat, name) => { await page.getByRole('button', { name: 'More options' }).click(); await page.waitForTimeout(350); await page.locator('[data-layer="menu"]').getByText(name, { exact: true }).click(); await page.waitForTimeout(450); };
for (const plat of ['ios', 'android']) {
  await test(`${plat}: D-01 delete confirmation doesn't say "permanently" and Undo still follows`, async () => {
    const { ctx, page } = await newPage(); await start(page, plat);
    await taskRow(page, 'Renew car registration').click(); await page.waitForTimeout(600); await page.getByRole('button', { name: 'Delete task' }).click(); await page.waitForTimeout(450);
    const body = (await page.locator('[data-layer="dialog"]').innerText()).replace(/\s+/g, ' ');
    assert(!/permanently/i.test(body) && body.includes('“Renew car registration” will be deleted.'), 'dialog: ' + body);
    await page.locator('[data-layer="dialog"]').getByRole('button', { name: 'Delete', exact: true }).click(); await page.waitForTimeout(700);
    assert(await page.getByRole('button', { name: 'Undo' }).isVisible(), 'Undo should follow the delete');
    noProblems(page); await ctx.close();
  });
  await test(`${plat}: D-02 About dialog uses the approved attribution`, async () => {
    const { ctx, page } = await newPage(); await start(page, plat); await openMenuItem(page, plat, plat === 'ios' ? 'About This Prototype' : 'About this prototype');
    const body = (await page.locator('[data-layer="dialog"]').innerText()).replace(/\s+/g, ' ');
    assert(!/designed by/i.test(body) && body.includes('Product vision, design direction and evaluation by Akis Kounellis') && body.includes('AI-assisted interface generation and development by Claude'), 'about: ' + body);
    noProblems(page); await ctx.close();
  });
  await test(`${plat}: D-03 with every task done, the Active filter shows one message, and the floating button is the only add action`, async () => {
    const { ctx, page } = await newPage({ viewport: { width: 390, height: 844 } }); await start(page, plat);
    // Today's tasks done while others stay open: the All view keeps its "All done for today" card.
    for (const t of ['Renew car registration', 'Submit Q4 budget draft to Priya', 'Review pull request #482']) { await page.getByRole('checkbox', { name: 'Complete task: ' + t }).click({ force: true }); await page.waitForTimeout(1500); }
    assert(await page.locator('[data-all-done]').isVisible(), 'All view should still show the all-done card');
    await page.getByRole('button', { name: 'Active', exact: true }).or(page.getByRole('radio', { name: 'Active' })).first().click(); await page.waitForTimeout(400);
    for (let i = 0; i < 6; i++) { const cb = page.getByRole('checkbox', { name: /^Complete task:/ }).first(); if (!(await cb.count())) break; await cb.click({ force: true }); await page.waitForTimeout(1500); }
    await page.waitForTimeout(500);
    const msgs = await page.locator('main').getByText(/Enjoy the rest of your day/).filter({ visible: true }).count();
    const adds = await page.locator('main').getByRole('button', { name: /^(New Task|Add task)$/ }).filter({ visible: true }).count();
    assert(msgs === 1 && !(await page.locator('[data-all-done]').isVisible()), `Active empty state: ${msgs} messages, card visible ${await page.locator('[data-all-done]').isVisible()}`);
    assert(adds === 0 && await page.locator('[data-fab] button').isVisible(), `add buttons in the list: ${adds}; the floating button stays the one add action`);
    await page.screenshot({ path: `${SHOTS}${plat}-uat-d03-active-done.png` });
    noProblems(page); await ctx.close();
  });
  await test(`${plat}: D-06 text fields keep visible borders in forced colours`, async () => {
    const { ctx, page } = await newPage({ viewport: { width: 390, height: 844 }, forcedColors: 'active' }); await start(page, plat);
    await page.locator('[data-fab] button').click(); await page.waitForTimeout(700);
    const r = await page.evaluate(() => ['#in-title', '#in-notes'].map(sel => { const el = document.querySelector('[data-layer="sheet"] ' + sel); const box = el.closest('.m3-field-box, .f-wrap'); const s = getComputedStyle(box);
      return { sel, style: s.borderTopStyle, w: parseFloat(s.borderTopWidth), bottom: s.borderBottomStyle }; }));
    assert(r.every(x => x.style !== 'none' && x.w >= 1 && x.bottom !== 'none'), 'field borders in forced colours: ' + JSON.stringify(r));
    await page.screenshot({ path: `${SHOTS}${plat}-uat-d06-forced-sheet.png` });
    noProblems(page); await ctx.close();
  });
  await test(`${plat}: D-07 an open page rolls over to the new day at midnight`, async () => {
    const { ctx, page } = await newPage({ viewport: { width: 390, height: 844 }, timezoneId: 'Europe/Athens' });
    await page.clock.install({ time: new Date('2026-11-23T23:59:00+02:00') }); await start(page, plat);
    const date = () => page.evaluate(() => document.body.innerText.match(/(Monday|Tuesday), November \d+/)?.[0]);
    assert(await date() === 'Monday, November 23', 'start date ' + await date());
    await page.clock.runFor(90000); await page.waitForTimeout(300);
    assert(await date() === 'Tuesday, November 24', 'after midnight, idle: ' + await date());
    const sub = (await taskRow(page, 'Renew car registration').innerText()).replace(/\s+/g, ' ');
    assert(/Due 3 days ago/.test(sub), 'overdue label not refreshed: ' + sub);
    noProblems(page); await ctx.close();
  });
  await test(`${plat}: D-08 one damaged saved task is skipped; the valid tasks are kept and backed up`, async () => {
    const key = `dailyTasks.${plat}.tasks`, raw = JSON.stringify({ schema: 1, savedAt: new Date().toISOString(), tasks: [
      { id: 'a', title: 'Kept task one', notes: '', due: null, done: false, completedAt: null, createdAt: new Date().toISOString() },
      { id: 'b', title: 'Kept task two', notes: '', due: null, done: true, completedAt: new Date().toISOString(), createdAt: new Date().toISOString() },
      { id: 'bad', title: 42, due: null } ] });
    const { ctx, page } = await newPage(); await ctx.addInitScript(([k, v]) => { if (!sessionStorage.getItem('seeded')) { localStorage.setItem(k, v); localStorage.setItem('dailyTasks.onboarded', '1'); localStorage.setItem('dailyTasksIOS.onboarded', '1'); sessionStorage.setItem('seeded', '1'); } }, [key, raw]);
    await start(page, plat); await page.waitForTimeout(600);
    assert(await page.locator('[data-open]').count() === 2 && await taskRow(page, 'Kept task one').count() === 1, 'rows: ' + await page.locator('[data-open]').count());
    const msg = (await page.locator('[role=status],[role=alert]').allInnerTexts()).join(' ');
    assert(/1 saved task couldn’t be read and was skipped/.test(msg), 'message: ' + msg);
    assert(await page.evaluate(([k, v]) => localStorage.getItem(k + '.unreadable') === v, [key, raw]), 'backup not kept');
    noProblems(page); await ctx.close();
  });
  await test(`${plat}: D-08 plural count, and a list with nothing readable falls back to the samples`, async () => {
    const key = `dailyTasks.${plat}.tasks`, ok = { id: 'a', title: 'Kept task', notes: '', due: null, done: false, completedAt: null, createdAt: new Date().toISOString() };
    for (const [tasks, rows, re] of [[[ok, { id: 7 }, null], 1, /^2 saved tasks couldn’t be read and were skipped$/], [[{ id: 7 }, { title: 'no id' }], 8, /^Saved tasks couldn’t be read, so the sample tasks were restored$/]]) {
      const raw = JSON.stringify({ schema: 1, savedAt: new Date().toISOString(), tasks });
      const { ctx, page } = await newPage(); await ctx.addInitScript(([k, v]) => { if (!sessionStorage.getItem('seeded')) { localStorage.setItem(k, v); localStorage.setItem('dailyTasks.onboarded', '1'); localStorage.setItem('dailyTasksIOS.onboarded', '1'); sessionStorage.setItem('seeded', '1'); } }, [key, raw]);
      await start(page, plat); await page.waitForTimeout(600);
      const msgs = (await page.locator('[role=status],[role=alert]').allInnerTexts()).map(t => t.trim()).filter(Boolean);
      assert(await page.locator('[data-open]').count() === rows && msgs.some(m => re.test(m)), `rows ${await page.locator('[data-open]').count()}, messages ${JSON.stringify(msgs)}`);
      assert(await page.evaluate(([k, v]) => localStorage.getItem(k + '.unreadable') === v, [key, raw]), 'backup not kept');
      // The readable tasks were saved back, so a reload shows them without repeating the message.
      await page.reload(); await page.waitForTimeout(1500);
      const again = (await page.locator('[role=status],[role=alert]').allInnerTexts()).join(' ');
      assert(await page.locator('[data-open]').count() === rows && !/couldn’t be read/.test(again), 'after reload: ' + again);
      noProblems(page); await ctx.close();
    }
  });
  await test(`${plat}: D-12 "weren’t changed" is true: a failed load, and a failed retry, leave saved data untouched`, async () => {
    for (const q of ['?state=error', '?state=error-retry-fails']) {
      const { ctx, page } = await newPage(); await start(page, plat); await page.waitForTimeout(400);
      await taskRow(page, 'Renew car registration').getByRole('checkbox').or(page.getByRole('checkbox', { name: 'Complete task: Renew car registration' })).first().click({ force: true }); await page.waitForTimeout(1500);
      const snap = () => page.evaluate(() => JSON.stringify(Object.keys(localStorage).sort().map(k => [k, k.endsWith('.tasks') ? JSON.parse(localStorage.getItem(k)).tasks : localStorage.getItem(k)])));
      const before = await snap();
      await page.goto(page.url().split('?')[0] + q); await page.waitForTimeout(1400);
      assert(/weren’t changed/.test(await page.locator('main').innerText()), q + ': message missing');
      if (q.endsWith('fails')) { await page.locator('[data-empty-action] button').click(); await page.waitForTimeout(1400); assert(/weren’t changed/.test(await page.locator('main').innerText()), 'retry: message missing'); }
      assert(await snap() === before, q + ': saved data changed');
      noProblems(page); await ctx.close();
    }
  });
  await test(`${plat}: forced colours: the sheet, dialog, menu and date picker each keep a visible edge`, async () => {
    const { ctx, page } = await newPage({ viewport: { width: 390, height: 844 }, forcedColors: 'active' }); await start(page, plat);
    const edge = layer => page.evaluate(l => { const root = document.querySelector(`[data-layer="${l}"]`);
      return [...root.querySelectorAll('*')].some(e => { const r = e.getBoundingClientRect(), s = getComputedStyle(e); return r.width > 150 && r.height > 120 && r.width < innerWidth + 1 && s.borderTopStyle !== 'none' && parseFloat(s.borderTopWidth) >= 1 && s.borderLeftStyle !== 'none'; }); }, layer);
    const found = {};
    await page.locator('[data-fab] button').click(); await page.waitForTimeout(700); found.sheet = await edge('sheet');
    await page.locator('[data-layer="sheet"]').getByRole('button', { name: plat === 'ios' ? /Pick a Date/ : /Pick a date/ }).click(); await page.waitForTimeout(600); found.picker = await edge('picker');
    await page.keyboard.press('Escape'); await page.waitForTimeout(400); await page.keyboard.press('Escape'); await page.waitForTimeout(600);
    await page.getByRole('button', { name: 'More options' }).click(); await page.waitForTimeout(400); found.menu = await edge('menu');
    await page.locator('[data-layer="menu"]').getByText(plat === 'ios' ? 'About This Prototype' : 'About this prototype', { exact: true }).click(); await page.waitForTimeout(500); found.dialog = await edge('dialog');
    // The iOS sheet fills the screen, so it needs no edge of its own.
    if (plat === 'ios') delete found.sheet;
    assert(Object.values(found).every(Boolean), 'edges: ' + JSON.stringify(found));
    noProblems(page); await ctx.close();
  });
  await test(`${plat}: D-12 load error explains what happened without repeating the heading`, async () => {
    const { ctx, page } = await newPage(); await start(page, plat, '?state=error'); await page.waitForTimeout(1400);
    const t = (await page.locator('main').innerText()).replace(/\s+/g, ' ');
    assert(t.includes('Your saved tasks weren’t changed. Try again.') && !/Something went wrong/.test(t), 'error copy: ' + t.slice(0, 160));
    noProblems(page); await ctx.close();
  });
}
for (const plat of ['ios', 'android']) await test(`${plat}: D-04 date picker keeps every rapid arrow-key press, with Enter straight after`, async () => {
  const { ctx, page } = await newPage(); await start(page, plat);
  const sheet = page.locator('[data-layer="sheet"]');
  await page.locator('[data-fab] button').click(); await page.waitForTimeout(600); await sheet.locator('#in-title').fill('Rapid keys');
  await sheet.getByRole('button', { name: plat === 'ios' ? /Pick a Date/ : /Pick a date/ }).click(); await page.waitForTimeout(600);
  // No waits: key repeat outpaces any delayed focus. The target is ten days from today (computed, not hardcoded, so the test holds on any date).
  const want = await page.evaluate(() => { const d = new Date(); d.setDate(d.getDate() + 10); return { long: d.toLocaleDateString('en-US', { month: 'long', day: 'numeric', year: 'numeric' }), short: d.toLocaleDateString('en-US', { month: 'short', day: 'numeric' }) }; });
  for (let i = 0; i < 10; i++) await page.keyboard.press('ArrowRight');
  const got = await page.evaluate(() => document.activeElement.getAttribute('aria-label') || '');
  assert(got.includes(want.long), `focus straight after the presses: ${got}, expected ${want.long}`);
  await page.keyboard.press('Enter'); await page.waitForTimeout(150);
  await page.getByRole('button', { name: plat === 'ios' ? 'Done' : 'OK', exact: true }).click(); await page.waitForTimeout(300);
  await sheet.getByRole('button', { name: plat === 'ios' ? 'Add task' : 'Create', exact: true }).click(); await page.waitForTimeout(1300);
  const sub = (await taskRow(page, 'Rapid keys').innerText()).replace(/\s+/g, ' ');
  assert(sub.includes(want.short), `saved date: ${sub}, expected ${want.short}`);
  noProblems(page); await ctx.close();
});
await test('ios: D-05 selected filter segment is marked at 3:1 in light and dark, and in forced colours', async () => {
  const lum = c => { const [r, g, b] = c.match(/[\d.]+/g).slice(0, 3).map(Number).map(v => { v /= 255; return v <= .04045 ? v / 12.92 : ((v + .055) / 1.055) ** 2.4; }); return .2126 * r + .7152 * g + .0722 * b; };
  const cr = (a, b) => { const [x, y] = [lum(a), lum(b)].sort((p, q) => q - p); return (x + .05) / (y + .05); };
  for (const scheme of ['light', 'dark']) {
    const { ctx, page } = await newPage({ viewport: { width: 390, height: 844 }, colorScheme: scheme }); await start(page, 'ios');
    const s = await page.evaluate(() => { const b = document.querySelector('[aria-label="Filter tasks"] [aria-pressed="true"]'), g = b.parentElement, cs = getComputedStyle(b);
      // Composite the translucent track over the first opaque backdrop behind it.
      const rgba = c => { const v = c.match(/[\d.]+/g).map(Number); return [v[0], v[1], v[2], v.length > 3 ? v[3] : 1]; };
      const layers = []; for (let e = g; e; e = e.parentElement) { const c = rgba(getComputedStyle(e).backgroundColor); if (c[3] > 0) layers.push(c); if (c[3] === 1) break; }
      let out = layers.length && layers[layers.length - 1][3] === 1 ? layers.pop().slice(0, 3) : [255, 255, 255];
      for (const c of layers.reverse()) out = out.map((v, i) => c[i] * c[3] + v * (1 - c[3]));
      return { border: cs.borderTopColor, style: cs.borderTopStyle, w: parseFloat(cs.borderTopWidth), track: 'rgb(' + out.map(Math.round).join(', ') + ')' }; });
    assert(s.style !== 'none' && s.w >= 1 && cr(s.border, s.track) >= 3, `${scheme}: selected border ${JSON.stringify(s)} ratio ${cr(s.border, s.track).toFixed(2)}`);
    await page.locator('[aria-label="Filter tasks"]').screenshot({ path: `${SHOTS}ios-uat-d05-segmented-${scheme}.png` });
    noProblems(page); await ctx.close();
  }
  const { ctx, page } = await newPage({ viewport: { width: 390, height: 844 }, forcedColors: 'active' }); await start(page, 'ios');
  const f = await page.evaluate(() => [...document.querySelectorAll('[aria-label="Filter tasks"] button')].map(b => { const s = getComputedStyle(b); return { p: b.getAttribute('aria-pressed'), style: s.borderTopStyle, w: parseFloat(s.borderTopWidth), c: s.borderTopColor, bg: s.backgroundColor }; }));
  const on = f.find(x => x.p === 'true'), off = f.filter(x => x.p === 'false');
  assert(on.style !== 'none' && on.w >= 1 && off.every(x => x.c !== on.c && x.bg !== on.bg), 'forced colours: ' + JSON.stringify(f));
  await page.locator('[aria-label="Filter tasks"]').screenshot({ path: `${SHOTS}ios-uat-d05-segmented-forced.png` });
  noProblems(page); await ctx.close();
});
await test('ios: D-09 title shows a character count from 60 characters', async () => {
  const { ctx, page } = await newPage(); await start(page, 'ios');
  await page.locator('[data-fab] button').click(); await page.waitForTimeout(600);
  const footer = () => page.locator('[data-layer="sheet"] #sup-title').innerText();
  await page.locator('#in-title').fill('a'.repeat(59)); assert(!/\/80/.test(await footer()), 'counter too early: ' + await footer());
  await page.locator('#in-title').fill('a'.repeat(65)); assert(/65\/80/.test(await footer()), 'no counter at 65: ' + await footer());
  await page.locator('#in-title').fill('a'.repeat(120)); assert(/80\/80/.test(await footer()), 'no counter at the limit: ' + await footer());
  await page.locator('[data-layer="sheet"]').screenshot({ path: `${SHOTS}ios-uat-d09-counter.png` });
  noProblems(page); await ctx.close();
});
await test('android: D-10 menu names the platform switch "View iOS version", like the page header', async () => {
  const { ctx, page } = await newPage(); await start(page, 'android');
  await page.getByRole('button', { name: 'More options' }).click(); await page.waitForTimeout(350);
  const items = await page.locator('[data-layer="menu"]').innerText();
  assert(/View iOS version/.test(items) && !/Switch to iOS version/.test(items), 'menu: ' + items.replace(/\s+/g, ' '));
  noProblems(page); await ctx.close();
});
await test('site: D-11 a 404 page exists with links to both prototypes and passes axe', async () => {
  assert(existsSync(new URL('../dist/404.html', import.meta.url)), 'dist/404.html missing');
  const { ctx, page } = await newPage({ viewport: { width: 390, height: 844 } }); await page.goto(`${BASE}/404.html`); await page.waitForTimeout(300);
  assert(await page.getByRole('heading', { level: 1 }).innerText() === 'Page not found', 'heading');
  assert(await page.getByRole('link', { name: 'Explore iOS Prototype' }).getAttribute('href') === '/ios/' && await page.getByRole('link', { name: 'Explore Android Prototype' }).getAttribute('href') === '/android/', 'links');
  assert(await page.evaluate(() => document.querySelector('meta[name=robots]')?.content) === 'noindex', 'noindex');
  await axe(page, '404 page'); await page.screenshot({ path: `${SHOTS}site-404.png` });
  noProblems(page); await ctx.close();
});

console.log('\nVISUAL REGRESSIONS');
for (const plat of ['ios', 'android']) {
  await test(`${plat}: full-screen layouts keep top controls at least 8 px from the screen edge`, async () => {
    for (const [w, h] of [[320, 568], [390, 844], [844, 390]]) {
      const { ctx, page } = await newPage({ viewport: { width: w, height: h }, hasTouch: true, isMobile: true }); await start(page, plat);
      const more = await page.getByRole('button', { name: 'More options' }).boundingBox();
      assert(more.y >= 8, `${w}x${h}: More options is ${Math.round(more.y)} px from the top`);
      await page.locator('[data-open]').first().click(); await page.waitForTimeout(600);
      const back = await page.getByRole('button', { name: /back/i }).first().boundingBox();
      assert(back.y >= 8, `${w}x${h}: Back is ${Math.round(back.y)} px from the top`);
      await ctx.close();
    }
  });
  await test(`${plat}: page header is centred over the device frame when it wraps (tablet)`, async () => {
    const { ctx, page } = await newPage({ viewport: { width: 768, height: 1024 } }); await start(page, plat);
    // Each line of the header (one line, or two when it wraps) is centred on the page, like the device frame below it.
    const c = await page.evaluate(() => {
      const n = document.querySelector('nav[aria-label="Prototype"]'), lines = [];
      [...n.children].map(k => k.getBoundingClientRect()).sort((a, b) => a.top - b.top).forEach(r => {
        const line = lines.find(l => r.top < l.bottom && r.bottom > l.top);   // same visual line = vertical overlap
        if (line) { line.left = Math.min(line.left, r.left); line.right = Math.max(line.right, r.right); line.bottom = Math.max(line.bottom, r.bottom); }
        else lines.push({ top: r.top, bottom: r.bottom, left: r.left, right: r.right });
      });
      return { centres: lines.map(l => (l.left + l.right) / 2), mid: innerWidth / 2 };
    });
    c.centres.forEach(k => assert(Math.abs(k - c.mid) <= 2, `header line centred at ${Math.round(k)}, page centre ${c.mid}`));
    await ctx.close();
  });
  await test(`${plat}: task titles balance their last line (text-wrap: pretty)`, async () => {
    const { ctx, page } = await newPage(); await start(page, plat);
    const tw = await page.evaluate(() => { const s = document.querySelector('[data-open] span span'); const cs = getComputedStyle(s); return cs.textWrapStyle || cs.textWrap || ''; });
    assert(/pretty/.test(tw), 'title text-wrap is ' + tw);
    await ctx.close();
  });
}
await test('ios: the labelled New Task button uses the opaque glass material', async () => {
  for (const scheme of ['light', 'dark']) {
    const { ctx, page } = await newPage({ colorScheme: scheme }); await start(page, 'ios');
    const a = await page.evaluate(() => { const m = getComputedStyle(document.querySelector('[data-fab] button')).backgroundColor.match(/rgba?\(([^)]+)\)/)[1].split(/[ ,\/]+/).filter(Boolean); return m[3] === undefined ? 1 : Number(m[3]); });
    assert(a >= 0.9, `${scheme}: FAB background alpha ${a}`);
    await ctx.close();
  }
});

// UAT refinements, 2 December 2026 (findings A to H). Each test names its finding.
console.log('\nUAT 2 DECEMBER');
const toggleBtn = page => page.locator('[data-detail-toggle] button');
const liveText = page => page.evaluate(() => [...document.querySelectorAll('[aria-live]')].map(e => e.textContent.trim()).filter(Boolean).join(' / '));
const visibleUndo = async page => (await page.getByRole('button', { name: 'Undo' }).count()) > 0 && await page.getByRole('button', { name: 'Undo' }).first().isVisible();
for (const plat of ['ios', 'android']) {
  const doneLabel = plat === 'ios' ? 'Mark as Complete' : 'Mark as complete', reopenLabel = plat === 'ios' ? 'Reopen Task' : 'Reopen task';

  await test(`${plat}: C completing and reopening from Task Details: no Undo, the button and status change, one announcement each, saved`, async () => {
    const { ctx, page } = await newPage(); await start(page, plat);
    await taskRow(page, 'Book dentist appointment').click(); await page.waitForTimeout(600);
    await toggleBtn(page).focus(); await page.keyboard.press('Enter'); await page.waitForTimeout(500);
    assert(!(await visibleUndo(page)), 'Undo shown after completing from details');
    assert(await page.locator('[data-toast], .m3-snackbar').count() === 0, 'a toast or snackbar is shown');
    assert((await toggleBtn(page).textContent()).includes(reopenLabel), 'button did not become ' + reopenLabel);
    assert(await liveText(page) === 'Task completed', 'announcement: ' + await liveText(page));
    assert(await page.evaluate(() => !!document.activeElement.closest('[data-detail-toggle]')), 'focus left the button');
    await page.keyboard.press('Enter'); await page.waitForTimeout(500);
    assert(!(await visibleUndo(page)), 'Undo shown after reopening from details');
    assert((await toggleBtn(page).textContent()).includes(doneLabel), 'button did not return to ' + doneLabel);
    assert(await liveText(page) === 'Task reopened', 'announcement: ' + await liveText(page));
    // Rapid repeats end in the right state, which is saved.
    for (let i = 0; i < 5; i++) { await toggleBtn(page).click(); await page.waitForTimeout(60); }
    await page.waitForTimeout(400);
    assert((await toggleBtn(page).textContent()).includes(reopenLabel), 'after five quick presses the task should be completed');
    await page.reload(); await page.waitForTimeout(900);
    await taskRow(page, 'Book dentist appointment').waitFor();
    assert(await page.getByLabel(/task: Book dentist appointment/).isChecked(), 'completion from details not saved');
    noProblems(page); await ctx.close();
  });

  await test(`${plat}: C list completion keeps Undo; a pending Undo can't outlive a later change made in Task Details`, async () => {
    const { ctx, page } = await newPage(); await start(page, plat);
    await page.getByLabel('Complete task: Review pull request #482').check(); await page.waitForTimeout(400);
    assert(await visibleUndo(page), 'list completion should still offer Undo');
    await taskRow(page, 'Review pull request #482').click(); await page.waitForTimeout(600);
    assert(!(await visibleUndo(page)), 'the list Undo should not follow into details');
    await toggleBtn(page).click(); await page.waitForTimeout(400);
    await page.getByRole('button', { name: P[plat].back }).click(); await page.waitForTimeout(700);
    assert(!(await visibleUndo(page)), 'no Undo after returning');
    assert(!(await page.getByLabel(/task: Review pull request #482/).isChecked()), 'task should be open again (reopened in details)');
    // Deletion keeps its confirmation and Undo.
    await taskRow(page, 'Book dentist appointment').click(); await page.waitForTimeout(500);
    await page.getByRole('button', { name: 'Delete task' }).click(); await page.waitForTimeout(400);
    await page.getByRole('button', { name: 'Delete', exact: true }).click(); await page.waitForTimeout(500);
    assert(await visibleUndo(page), 'delete should still offer Undo');
    noProblems(page); await ctx.close();
  });
}

// iOS device frame (A, D, E, F) at the desktop frame and at phone width, light and dark.
// MUAT-01 (3 December 2026): the large sheet follows the native iOS 26.2 reference. The presenting screen stays full size
// and in place (no scaling, offset, rounded card or hidden toolbar); the sheet starts directly below the status bar.
const iosModal = page => page.evaluate(() => {
  const scr = document.querySelector('[data-ios-screen]'), z = parseFloat(getComputedStyle(scr).zoom) || 1, box = scr.getBoundingClientRect();
  const app = document.querySelector('[data-layer="app"]'), dlg = document.querySelector('[data-layer="sheet"] [role="dialog"], [data-layer="edit"] [role="dialog"]');
  const dim = document.querySelector('[data-status-dim]'), dim2 = document.querySelector('[data-status-dim-over-sheet]');
  const bar = dim.tagName === 'SPAN' ? dim.parentElement : dim; // the frame's status bar, or the strip over the device status bar
  const ind = [...scr.children].filter(e => e.getAttribute('aria-hidden') === 'true').pop();
  const island = [...bar.children].find(e => e.tagName === 'SPAN' && getComputedStyle(e).width === '126px');
  const rel = r => ({ top: (r.top - box.top) / z, left: (r.left - box.left) / z, width: r.width / z, height: r.height / z });
  const ar = app.getBoundingClientRect(), main = app.querySelector('main');
  return {
    frame: dim.tagName === 'SPAN', screenW: box.width / z,
    app: { ...rel(ar), transform: getComputedStyle(app).transform, radius: getComputedStyle(app).borderTopLeftRadius, inert: app.inert,
      headerOpacity: getComputedStyle(app.querySelector('header')).opacity, h1: app.querySelector('h1')?.textContent.trim(), scrollTop: main ? main.scrollTop : null },
    sheet: dlg ? { ...rel(dlg.getBoundingClientRect()), radius: getComputedStyle(dlg).borderTopLeftRadius, modal: dlg.getAttribute('aria-modal') } : null,
    barBottom: rel(bar.getBoundingClientRect()).top + rel(bar.getBoundingClientRect()).height,
    barBg: getComputedStyle(bar).backgroundColor, barFg: getComputedStyle(bar).color, island: island ? getComputedStyle(island).backgroundColor : null,
    dim: getComputedStyle(dim).opacity, dim2: dim2 ? getComputedStyle(dim2).opacity : 'missing',
    ind: dim.tagName === 'SPAN' && ind ? getComputedStyle(ind).backgroundColor : null,
    active: document.activeElement.id || document.activeElement.getAttribute('aria-label') || document.activeElement.textContent.trim().slice(0, 30),
    activeInDialog: !!(dlg && dlg.contains(document.activeElement)), activeInFab: !!document.activeElement.closest('[data-fab]')
  };
});
for (const [vp, label] of [[{ width: 1440, height: 1000 }, 'desktop frame'], [{ width: 390, height: 844 }, 'phone width']]) {
  for (const scheme of ['light', 'dark']) {
    await test(`ios: A/E ${label}, ${scheme}: New Task and Edit Task keep the full-size presenting screen; sheet below the status bar; inert, scroll, focus and indicator`, async () => {
      const { ctx, page } = await newPage({ viewport: vp, colorScheme: scheme }); await start(page, 'ios');
      const fg = scheme === 'dark' ? 'rgb(255, 255, 255)' : 'rgb(0, 0, 0)';
      const rest = await iosModal(page);
      assert(rest.dim === '0' && rest.dim2 === '0' && !rest.app.inert, 'at rest: no dimming, app interactive ' + JSON.stringify(rest));
      // State to preserve: Today scrolled part way down.
      await page.evaluate(() => { document.querySelector('[data-layer="app"] main').scrollTop = 120; });
      await page.waitForTimeout(150);
      const before = (await iosModal(page)).app;
      assert(before.scrollTop === 120, 'Today should scroll to 120, got ' + before.scrollTop);

      const check = async (what, h1, scrollTop) => {
        const g = await iosModal(page);
        // Presenting screen: the actual screen, full size and in place, toolbar still shown.
        assert(g.app.transform === 'none' && g.app.radius === '0px', `${what}: presenting screen scaled or rounded ` + JSON.stringify(g.app));
        assert(Math.abs(g.app.top - rest.app.top) <= 0.5 && Math.abs(g.app.width - rest.app.width) <= 0.5 && Math.abs(g.app.height - rest.app.height) <= 0.5,
          `${what}: presenting screen moved or resized ` + JSON.stringify({ rest: rest.app, now: g.app }));
        assert(g.app.headerOpacity === '1' && g.app.h1 === h1, `${what}: presenting screen should be ${h1} with its toolbar ` + JSON.stringify(g.app));
        if (scrollTop !== null) assert(g.app.scrollTop === scrollTop, `${what}: scroll position ${g.app.scrollTop}, expected ${scrollTop}`);
        // Geometry: the sheet starts at the status bar bottom, full width, 37 pt corners, modal.
        assert(g.sheet && Math.abs(g.sheet.top - g.barBottom) <= 1, `${what}: sheet top ${g.sheet && g.sheet.top} vs status bar bottom ${g.barBottom}`);
        assert(Math.abs(g.sheet.width - g.screenW) <= 0.5 && g.sheet.radius === '37px' && g.sheet.modal === 'true', `${what}: sheet shape ` + JSON.stringify(g.sheet));
        // Status bar: dimmed with the presenting screen; in the frame, foreground and Dynamic Island follow the appearance.
        assert(g.dim === '1' && g.dim2 === '0', `${what}: status bar dimming ${g.dim}/${g.dim2}`);
        if (g.frame) {
          assert(scheme === 'dark' || g.barBg !== 'rgb(0, 0, 0)', `${what}: light status bar background should not be black, got ${g.barBg}`);
          assert(g.barFg === fg && g.island === 'rgb(0, 0, 0)', `${what}: status bar foreground ${g.barFg}, island ${g.island}`);
          assert(g.ind === fg, `${what}: home indicator ${g.ind}, expected ${fg}`);
        }
        // Inert background, focus in the sheet, and Tab never leaves it.
        assert(g.app.inert && g.active === 'in-title' && g.activeInDialog, `${what}: inert ${g.app.inert}, focus ${g.active}`);
        for (let i = 0; i < 12; i++) await page.keyboard.press('Tab');
        assert((await iosModal(page)).activeInDialog, `${what}: Tab moved focus out of the sheet`);
      };

      await page.locator('[data-fab] button').click(); await page.waitForTimeout(900);
      await check('New Task', 'Today', 120);
      await page.keyboard.press('Escape'); await page.waitForTimeout(800);
      let g = await iosModal(page);
      assert(!g.app.inert && g.dim === '0' && g.app.scrollTop === 120 && g.activeInFab, 'after New Task: interactive, undimmed, scroll kept, focus on Add task ' + JSON.stringify(g));

      await page.evaluate(() => { document.querySelector('[data-layer="app"] main').scrollTop = 0; });
      await taskRow(page, 'Renew car registration').click(); await page.waitForTimeout(700);
      await page.getByRole('button', { name: 'Edit task' }).click(); await page.waitForTimeout(900);
      await check('Edit Task', 'Renew car registration', null);
      await page.keyboard.press('Escape'); await page.waitForTimeout(800);
      g = await iosModal(page);
      assert(!g.app.inert && g.dim === '0' && g.app.h1 === 'Renew car registration' && g.active === 'Edit task', 'after Edit Task: back on Task Details, focus on Edit task ' + JSON.stringify(g));
      noProblems(page); await ctx.close();
    });
  }
}

await test('ios: D a dialog dims the status bar with the content; nested picker and Discard add a second dim over the sheet; F the home indicator follows the appearance', async () => {
  for (const scheme of ['light', 'dark']) {
    const { ctx, page } = await newPage({ colorScheme: scheme }); await start(page, 'ios');
    const want = scheme === 'dark' ? 'rgb(255, 255, 255)' : 'rgb(0, 0, 0)';
    let s = await iosModal(page); assert(s.dim === '0' && s.dim2 === '0' && s.ind === want, `${scheme} Today ` + JSON.stringify(s));
    await page.locator('[data-fab] button').click(); await page.waitForTimeout(800);
    s = await iosModal(page); assert(s.dim === '1' && s.dim2 === '0' && s.ind === want, `${scheme} New Task ` + JSON.stringify(s));
    await page.locator('[data-layer="sheet"] #in-title').fill('Keep');
    await page.getByRole('button', { name: /Pick a Date/ }).click(); await page.waitForTimeout(500);
    s = await iosModal(page); assert(s.dim === '1' && s.dim2 === '1' && s.ind === want, `${scheme} date picker over the sheet ` + JSON.stringify(s));
    assert(await page.evaluate(() => !!document.querySelector('[data-layer="sheet"]').closest('[inert]') || document.querySelector('[data-layer="sheet"]').inert), `${scheme}: sheet behind the picker should be inert`);
    await page.keyboard.press('Escape'); await page.waitForTimeout(400);
    s = await iosModal(page); assert(s.dim === '1' && s.dim2 === '0', `${scheme} picker closed ` + JSON.stringify(s));
    assert(await page.locator('[data-layer="sheet"] #in-title').inputValue() === 'Keep', `${scheme}: title lost after the picker`);
    await page.keyboard.press('Escape'); await page.waitForTimeout(400);
    s = await iosModal(page); assert(s.ind === want && s.dim === '1' && s.dim2 === '1', `${scheme} Discard over the sheet ` + JSON.stringify(s));
    await page.getByRole('button', { name: 'Discard' }).click(); await page.waitForTimeout(800);
    s = await iosModal(page); assert(s.dim === '0' && s.dim2 === '0' && !s.app.inert, `${scheme} after Discard ` + JSON.stringify(s));
    await taskRow(page, 'Renew car registration').click(); await page.waitForTimeout(600);
    await page.getByRole('button', { name: 'Delete task' }).click(); await page.waitForTimeout(500);
    s = await iosModal(page); assert(s.dim === '1' && s.dim2 === '0' && s.ind === want, `${scheme} delete dialog ` + JSON.stringify(s));
    assert(await page.evaluate(() => document.activeElement.textContent.trim()) === 'Cancel', 'focus on Cancel');
    await page.keyboard.press('Escape'); await page.waitForTimeout(500);
    s = await iosModal(page); assert(s.dim === '0', 'dimming removed after closing');
    assert(await page.evaluate(() => document.activeElement.getAttribute('aria-label')) === 'Delete task', 'focus back on Delete task');
    noProblems(page); await ctx.close();
  }
});

await test('android: G the New Task sheet, date picker and dialogs dim the status bar background with the content', async () => {
  for (const scheme of ['light', 'dark']) {
    const { ctx, page } = await newPage({ colorScheme: scheme }); await start(page, 'android');
    const dim = () => page.evaluate(() => getComputedStyle(document.querySelector('[data-status-dim]')).opacity);
    assert(await dim() === '0', 'not dimmed at rest');
    await page.locator('[data-fab] button').click(); await page.waitForTimeout(700);
    assert(await dim() === '1', `${scheme}: sheet`);
    await page.getByRole('button', { name: /Pick a date/ }).click(); await page.waitForTimeout(500);
    assert(await dim() === '1', `${scheme}: date picker`);
    await page.keyboard.press('Escape'); await page.waitForTimeout(400); await page.keyboard.press('Escape'); await page.waitForTimeout(700);
    assert(await dim() === '0', `${scheme}: back to rest`);
    await taskRow(page, 'Renew car registration').click(); await page.waitForTimeout(600);
    await page.getByRole('button', { name: 'Delete task' }).click(); await page.waitForTimeout(500);
    assert(await dim() === '1', `${scheme}: delete dialog`);
    await page.keyboard.press('Escape'); await page.waitForTimeout(500);
    assert(await dim() === '0', `${scheme}: after the dialog`);
    noProblems(page); await ctx.close();
  }
});

for (const [vp, extra, label] of [[{ width: 1440, height: 1000 }, {}, 'desktop frame'], [{ width: 390, height: 844 }, {}, 'phone'], [{ width: 720, height: 500 }, { deviceScaleFactor: 2 }, '200% zoom equivalent']]) {
  for (const scheme of ['light', 'dark']) {
    await test(`android: B ${label}, ${scheme}: the header keeps the surface colour at every scroll position; a divider shows only when scrolled; H it never rests half collapsed`, async () => {
      const { ctx, page } = await newPage({ viewport: vp, colorScheme: scheme, ...extra }); await start(page, 'android');
      const st = () => page.evaluate(() => {
        const ov = document.querySelector('[data-appbar-overlay]'), m = ov.parentElement.querySelector('main'), scr = document.querySelector('[data-dt-screen]');
        const surface = getComputedStyle(scr).backgroundColor;
        const bgs = [ov.querySelector('.m3-topbar'), ...ov.querySelectorAll('[data-progress], [role="group"]')].map(e => getComputedStyle(e).backgroundColor);
        const bar = [...scr.children].find(e => e.querySelector && e.querySelector('[data-status-dim]'));
        if (bar) bgs.push(getComputedStyle(bar).backgroundColor);
        const big = ov.querySelector('.m3-topbar-big');
        return { st: m.scrollTop, max: m.scrollHeight - m.clientHeight, bigH: big.offsetHeight, bigOp: +getComputedStyle(big).opacity, surface, bgs, shadow: getComputedStyle(ov).boxShadow };
      });
      const set = v => page.evaluate(v => { const m = document.querySelector('[data-appbar-overlay]').parentElement.querySelector('main'); m.scrollTop = v === 'end' ? m.scrollHeight : v; }, v);
      let s = await st();
      assert(s.bgs.every(b => b === s.surface) && s.shadow === 'none' && s.bigOp === 1, 'at the top ' + JSON.stringify(s));
      const bigH = s.bigH;
      // Less than half collapsed: opens again. More than half: closes. Never left in between.
      await set(Math.round(bigH * 0.3)); await page.waitForTimeout(900); s = await st();
      assert(s.st === 0, `after stopping at 30% the bar should reopen, scrollTop ${s.st}`);
      await set(Math.round(bigH * 0.7)); await page.waitForTimeout(900); s = await st();
      assert(Math.abs(s.st - bigH) <= 1 || s.max < bigH, `after stopping at 70% the bar should collapse, scrollTop ${s.st} of ${bigH}`);
      assert(s.bgs.every(b => b === s.surface), 'collapsed: header colour changed ' + JSON.stringify(s.bgs) + ' vs ' + s.surface);
      assert(s.shadow !== 'none' && s.bigOp === 0, 'collapsed: divider and hidden large title expected ' + JSON.stringify(s));
      await set('end'); await page.waitForTimeout(500); s = await st();
      assert(s.bgs.every(b => b === s.surface) && s.shadow !== 'none', 'end of list ' + JSON.stringify(s));
      noProblems(page); await ctx.close();
    });
  }
}

await test('android: H with reduced motion the bar still snaps open or closed (instantly)', async () => {
  const { ctx, page } = await newPage({ reducedMotion: 'reduce' }); await start(page, 'android');
  const bigH = await page.evaluate(() => document.querySelector('.m3-topbar-big').offsetHeight);
  await page.evaluate(v => { document.querySelector('[data-appbar-overlay]').parentElement.querySelector('main').scrollTop = v; }, Math.round(bigH * 0.6));
  await page.waitForTimeout(400);
  const t = await page.evaluate(() => document.querySelector('[data-appbar-overlay]').parentElement.querySelector('main').scrollTop);
  assert(Math.abs(t - bigH) <= 1, `scrollTop ${t}, expected ${bigH}`);
  noProblems(page); await ctx.close();
});

console.log('\nLANDING');
await test('landing page links to both prototypes and passes axe (light and dark)', async () => {
  for (const scheme of ['light', 'dark']) {
    const { ctx, page } = await newPage({ colorScheme: scheme });
    await page.goto(`${BASE}/`); await page.waitForTimeout(300);
    assert(await page.getByRole('link', { name: 'Explore iOS Prototype' }).getAttribute('href') === 'ios/', 'iOS link');
    assert(await page.getByRole('link', { name: 'Explore Android Prototype' }).getAttribute('href') === 'android/', 'Android link');
    const tally = await page.evaluate(() => [...document.querySelectorAll('.brand img')].filter(i => getComputedStyle(i).display !== 'none').map(i => ({ src: i.getAttribute('src'), ok: i.complete && i.naturalWidth > 0 })));
    assert(tally.length === 1 && tally[0].src === `tally-${scheme}.svg` && tally[0].ok, `landing ${scheme}: Tally variant ` + JSON.stringify(tally));
    await axe(page, `landing ${scheme}`);
    const over = await page.evaluate(() => document.documentElement.scrollWidth - window.innerWidth);
    assert(over <= 0, 'overflow');
    noProblems(page); await ctx.close();
  }
});

await browser.close(); server.close();
writeFileSync(new URL('./results.json', import.meta.url), JSON.stringify({ ranAt: new Date().toISOString(), passed: results.filter(r => r.ok).length, failed, results, axe: axeFindings }, null, 2));
console.log(`\n${results.length - failed} passed, ${failed} failed`);
process.exit(failed ? 1 : 0);

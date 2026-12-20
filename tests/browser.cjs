const assert = require('node:assert/strict');
const { chromium } = require('playwright');
(async () => {
  const b = await chromium.launch({
    executablePath: process.env.CHROMIUM || '/usr/bin/chromium',
    args: ['--no-sandbox'],
  });
  try {
    const p = await b.newPage({ viewport: { width: 844, height: 390 }, hasTouch: true, isMobile: true });
    p.setDefaultTimeout(2700);
    const errors = [];
    p.on('pageerror', (e) => errors.push(e.message));
    p.on('console', (m) => {
      if (m.type() === 'error') console.log(m.text());
    });
    await p.goto('file://' + process.cwd() + '/' + (process.argv[2] || 'index.html'));
    const snap = async (name) => {
      await p.waitForTimeout(420);
      await p.screenshot({ path: '/tmp/mcu-' + name + '.png' });
    };
    const tap = (a, v) =>
      p
        .locator('[data-action="' + a + '"]' + (v == null ? '' : '[data-arg="' + v + '"]'))
        .first()
        .tap();
    await snap('start');
    await tap('logo', 2);
    await tap('start');
    await tap('time', 0);
    await snap('home');
    await tap('go', 'design');
    await snap('design');
    await p.locator('[data-design-field=name]').fill('Vektor 100');
    for (let i = 1; i <= 4; i++) await tap('d-step', i);
    await tap('d-start');
    await tap('time', 4);
    await p.waitForFunction(() => s.products.length > 0, null, { timeout: 12000 });
    await tap('time', 0);
    await tap('d-factory');
    await snap('fab');
    await tap('qty', 10000);
    await tap('order');
    await p.evaluate(() => {
      for (let i = 0; i < 45; i++) advance(s);
      render();
      save();
    });
    await p.reload();
    assert.ok(await p.evaluate(() => s.units > 0 && s.products[0].name === 'Vektor 100' && !speed));
    for (let [width, height] of [
      [640, 320],
      [844, 390],
      [1280, 720],
    ]) {
      await p.setViewportSize({ width, height });
      for (let k of [
        'home',
        'design',
        'research',
        'lab',
        'market',
        'shop',
        'forum',
        'company',
        'factory',
      ]) {
        await p.evaluate((k) => go(k), k);
        let sizes = await p.evaluate(() =>
          ['hud', 'nav', 'view'].map((k) => $(k).scrollWidth - $(k).clientWidth),
        );
        assert.ok(
          sizes.every((v) => v <= 1),
          [width, k, sizes].join(),
        );
        if ((width === 640 && ['lab', 'design', 'home'].includes(k)) || (width === 1280 && k === 'home'))
          await snap(k + width);
      }
    }

    await p.setViewportSize({ width: 740, height: 360 });
    await tap('go', 'lab');
    await tap('l-tab', 'board');
    await tap('l-place', '8');
    assert.equal(await p.evaluate(() => s.products[0].lab.draft.pos.reg), 8);
    await tap('l-route', 2);
    await tap('l-start', 'board');
    await tap('go', 'home');
    await tap('skip');
    assert.equal(await p.evaluate(() => s.products[0].board.rev), 1);
    await tap('go', 'lab');
    await tap('l-tab', 'sdk');
    await tap('l-check');
    await tap('l-start', 'sdk');
    await tap('go', 'home');
    await tap('skip');
    if (await p.evaluate(() => !!s.products[0].lab.job)) await tap('skip');
    assert.equal(await p.evaluate(() => s.products[0].sdk), 1);
    await tap('go', 'company');
    await tap('section', 'Офис');
    await tap('office');
    await tap('go', 'home');
    await snap('expanded');
    await p.evaluate(() => {
      s.cash = -50000;
      for (let i = 0; i < 30; i++) advance(s);
      render();
    });
    await snap('loss');
    await tap('new');
    assert.ok(await p.locator('#company').isVisible());
    assert.deepEqual(errors, []);
    console.log('Touch, saves, layout, lab and restart passed');
  } finally {
    await b.close();
  }
})();

const fs = require('node:fs'),
  vm = require('node:vm'),
  assert = require('node:assert/strict');
const ctx = vm.createContext({});
for (const f of ['android/compat', 'sim', 'company', 'market', 'design', 'lab', 'game'])
  vm.runInContext(fs.readFileSync(f + '.js', 'utf8'), ctx);
function action(a, v = '') {
  return JSON.parse(ctx.run(a, String(v)));
}
action('load', 'null');
action('name', 'Orion');
for (const i of [4, 2, 1, 3, 0]) {
  const ui = action('logo', i);
  assert.equal(ui.reset, false);
  assert.equal(ui.rows[0][0].v, 'Orion');
  assert.equal(
    ui.rows[1].findIndex((x) => x.on),
    i,
  );
}
assert.equal(action('start').page, 'home');
for (const page of [
  'design',
  'research',
  'factory',
  'lab',
  'market',
  'forum',
  'shop',
  'company',
  'menu',
  'home',
]) {
  const frame = action('go', page);
  assert.ok(frame.rows.length, page);
}
action('go', 'design');
action('d-step', 4);
action('d-start');
action('skip');
for (const page of ['factory', 'lab', 'market', 'forum', 'shop', 'design', 'research'])
  assert.ok(action('go', page).rows.length);
for (const section of ['Офис', 'Финансы', 'Продвижение', 'Команда']) action('section', section);
const state = vm.runInContext('JSON.stringify(s)', ctx);
assert.equal(JSON.parse(state).products.length, 1);
assert.equal(action('load', state).hud[0].t, 'Orion');
console.log('Screens, logos and save reload passed');

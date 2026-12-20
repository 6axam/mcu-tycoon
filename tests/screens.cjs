const fs = require('node:fs'),
  vm = require('node:vm'),
  assert = require('node:assert/strict');
const ctx = vm.createContext({});
for (const f of ['android/compat', 'sim', 'company', 'market', 'design', 'lab', 'game'])
  vm.runInContext(fs.readFileSync(f + '.js', 'utf8'), ctx);
function action(a, v = '') {
  return JSON.parse(ctx.run(a, String(v)));
}
function cells(frame) {
  return frame.rows.flatMap((row) => (Array.isArray(row) ? row : []));
}
function press(button, value = button?.v) {
  assert.ok(button?.a, 'expected rendered button');
  return action(button.a, value);
}
function gameState() {
  return JSON.parse(vm.runInContext('JSON.stringify(s)', ctx));
}
assert.equal(action('load', 'null').workshop, undefined);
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
const home = action('start');
assert.equal(home.page, 'home');
const stationTargets = ['design', 'lab', 'factory', 'research', 'market', 'company'];
assert.deepEqual(home.workshop?.stations.map((station) => station.v), stationTargets);
for (const [i, target] of stationTargets.entries()) {
  const frame = action('go', 'home');
  const station = frame.workshop.stations[i];
  assert.equal(station.a, 'go');
  assert.equal(station.icon, target);
  assert.ok(station.t, target);
  assert.equal(typeof station.sub, 'string', target);
  const destination = press(station);
  assert.equal(destination.page, target);
  assert.equal(destination.workshop, undefined, target);
}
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
const chipName = 'Orion MCU';
const buildButton = (frame) => cells(frame).find((cell) => cell.a === 'd-start');
const nameField = (frame) => cells(frame).find((cell) => cell.a === 'd-edit-name');
const stepButton = (frame, label, to) =>
  cells(frame).find((cell) => cell.a === 'd-step' && cell.t === label && cell.v === String(to));
function next(frame, to) {
  assert.equal(frame.page, 'design');
  assert.equal(buildButton(frame), undefined);
  return press(stepButton(frame, 'Далее', to));
}
let wizard = press(action('go', 'home').workshop.stations[0]);
assert.equal(wizard.page, 'design');
const cashBeforeDesign = gameState().cash;
wizard = press(nameField(wizard), '');
wizard = next(wizard, 1);
wizard = press(stepButton(wizard, 'Назад', 0));
assert.equal(nameField(wizard).v, '');
for (let step = 1; step <= 4; step++) wizard = next(wizard, step);
assert.ok(wizard.rows.some((row) => row.note?.includes('Введите название и серию.')));
assert.equal(buildButton(wizard), undefined);
const rejected = action('d-start');
assert.equal(rejected.page, 'design');
assert.match(rejected.message, /Введите название и серию/);
assert.equal(gameState().cash, cashBeforeDesign);
assert.ok(!gameState().development);
assert.equal(gameState().products.length, 0);
wizard = action('d-step', 0);
wizard = press(nameField(wizard), chipName);
for (let step = 1; step <= 4; step++) wizard = next(wizard, step);
assert.equal(press(buildButton(wizard)).page, 'design');
assert.equal(gameState().development?.name, chipName);
assert.ok(gameState().cash < cashBeforeDesign);
action('skip');
for (const page of ['factory', 'lab', 'market', 'forum', 'shop', 'design', 'research'])
  assert.ok(action('go', page).rows.length);
for (const section of ['Офис', 'Финансы', 'Продвижение', 'Команда']) action('section', section);
const state = vm.runInContext('JSON.stringify(s)', ctx);
assert.equal(JSON.parse(state).products.length, 1);
assert.equal(JSON.parse(state).products[0].name, chipName);
assert.equal(action('load', state).hud[0].t, 'Orion');
console.log('Screens, workshop routing, MCU wizard, logos and save reload passed');

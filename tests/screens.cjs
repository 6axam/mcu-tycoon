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
const control = (frame, a, value) =>
  cells(frame).find((cell) => cell.a === a && (value === undefined || cell.v === String(value)));
const navTargets = ['home', 'design', 'factory', 'research', 'lab', 'market', 'shop', 'forum', 'company'];
const navControl = (frame, target) => frame.nav.find((button) => button.v === target);
function checkFrame(frame, target) {
  assert.equal(frame.page, target);
  assert.ok(Array.isArray(frame.rows) && frame.rows.length, target);
  assert.ok(Array.isArray(frame.hud) && frame.hud.length, target);
  assert.equal(typeof frame.message, 'string', target);
  assert.equal(typeof frame.reset, 'boolean', target);
  assert.ok(Number.isFinite(frame.speed), target);
  assert.deepEqual(frame.nav.map((button) => button.v).sort(), [...navTargets].sort(), target);
  assert.ok(frame.nav.every((button) => button.a === 'go' && button.t), target);
  assert.deepEqual(frame.nav.filter((button) => button.on).map((button) => button.v), [target]);
  return frame;
}
function front(frame, kind, hasSave) {
  assert.equal(frame.page, 'front');
  assert.equal(frame.front.kind, kind);
  assert.equal(frame.front.hasSave, hasSave);
  return frame;
}
const emptyFront = front(action('launch', 'null'), 'main', false);
const settings = front(press(control(emptyFront, 'front-settings')), 'settings', false);
const muted = front(press(control(settings, 'mute')), 'settings', false);
assert.equal(muted.front.muted, !settings.front.muted);
const unmuted = front(press(control(muted, 'mute')), 'settings', false);
const back = front(press(control(unmuted, 'front')), 'main', false);
assert.equal(press(control(back, 'front-play')).page, 'title');
const legacyTitle = action('load', 'null');
assert.equal(legacyTitle.page, 'title');
assert.equal(legacyTitle.workshop, undefined);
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
const home = checkFrame(action('start'), 'home');
assert.deepEqual(home.sales, []);
const navStart = gameState();
let navigated = home;
for (const target of navTargets) {
  navigated = checkFrame(press(navControl(navigated, target)), target);
  const state = gameState();
  assert.equal(state.name, navStart.name, target);
  assert.equal(state.day, navStart.day, target);
  assert.equal(state.cash, navStart.cash, target);
}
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
  assert.equal(destination.sales, undefined, target);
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
const chipSeries = 'Orion-Lab';
function creator(frame, step, stage) {
  assert.equal(frame.page, 'design');
  const view = frame.creator;
  assert.ok(view, 'expected a creator screen');
  assert.equal(view.step, step);
  assert.equal(view.total, 5);
  assert.equal(view.stage, stage);
  assert.equal(view.tabs.length, view.total);
  assert.deepEqual(view.tabs.filter((tab) => tab.on).map((tab) => Number(tab.v)), [step]);
  assert.deepEqual(view.fields, view.groups.flatMap((group) => group.fields));
  return view;
}
const buildButton = (frame) => cells(frame).find((cell) => cell.a === 'd-start');
const nameField = (frame) => cells(frame).find((cell) => cell.a === 'd-edit-name');
const stepButton = (frame, label, to) =>
  cells(frame).find((cell) => cell.a === 'd-step' && cell.t === label && cell.v === String(to));
function next(frame, to) {
  assert.equal(frame.page, 'design');
  assert.equal(buildButton(frame), undefined);
  const legacyNext = stepButton(frame, 'Далее', to);
  const next = frame.creator.actions.next;
  assert.equal(next.a, legacyNext.a);
  assert.equal(next.v, legacyNext.v);
  return press(next);
}
let wizard = press(action('go', 'home').workshop.stations[0]);
assert.equal(wizard.page, 'design');
const cashBeforeDesign = gameState().cash;
const identity = creator(wizard, 0, 'identity');
assert.deepEqual(identity.fields.map((field) => field.current.a), ['d-edit-name', 'd-edit-series']);
assert.equal(identity.fields[0].value, nameField(wizard).v);
assert.equal(identity.actions.start, null);
wizard = press(identity.fields[1].current, chipSeries);
wizard = press(nameField(wizard), '');
wizard = next(wizard, 1);
let platform = creator(wizard, 1, 'options');
const frequency = (view) => view.fields.find((field) => field.current?.a === 'd-set-mhz');
const originalMhz = Number(frequency(platform).current.v);
const fasterMhz = Number(frequency(platform).next.v);
assert.ok(fasterMhz > originalMhz);
wizard = press(frequency(platform).next);
platform = creator(wizard, 1, 'options');
assert.equal(Number(frequency(platform).current.v), fasterMhz);
assert.equal(gameState().designDraft.spec.mhz, fasterMhz);
wizard = press(frequency(platform).prev);
assert.equal(Number(frequency(creator(wizard, 1, 'options')).current.v), originalMhz);
wizard = press(stepButton(wizard, 'Назад', 0));
assert.equal(nameField(wizard).v, '');
assert.equal(creator(wizard, 0, 'identity').series, chipSeries);
for (let step = 1; step <= 4; step++) {
  wizard = next(wizard, step);
  creator(wizard, step, step === 4 ? 'price' : 'options');
}
const invalid = wizard.creator;
assert.ok(wizard.rows.some((row) => row.note?.includes('Введите название и серию.')));
assert.match(invalid.issue, /Введите название и серию/);
assert.equal(invalid.actions.start, null);
assert.equal(buildButton(wizard), undefined);
const rejected = action('d-start');
assert.equal(rejected.page, 'design');
assert.match(rejected.message, /Введите название и серию/);
assert.equal(gameState().cash, cashBeforeDesign);
assert.ok(!gameState().development);
assert.equal(gameState().products.length, 0);
wizard = press(invalid.actions.fix);
assert.equal(creator(wizard, 0, 'identity').step, 0);
wizard = press(nameField(wizard), chipName);
for (let step = 1; step <= 4; step++) wizard = next(wizard, step);
const pricing = creator(wizard, 4, 'price');
assert.equal(pricing.name, chipName);
assert.equal(pricing.series, chipSeries);
assert.equal(pricing.issue, '');
assert.equal(pricing.actions.next, null);
assert.equal(pricing.actions.start.a, buildButton(wizard).a);
assert.ok(Number.isFinite(pricing.price) && pricing.price > pricing.minPrice);
wizard = press(pricing.actions.priceUp);
const changedPrice = creator(wizard, 4, 'price').price;
assert.equal(changedPrice, Number((pricing.price + 0.1).toFixed(2)));
assert.equal(wizard.creator.margin, Number((changedPrice - wizard.creator.cost).toFixed(2)));
const started = press(wizard.creator.actions.start);
assert.equal(started.page, 'design');
assert.equal(started.creator ?? null, null);
assert.equal(gameState().development?.name, chipName);
assert.equal(gameState().development?.price, changedPrice);
assert.ok(gameState().cash < cashBeforeDesign);
action('skip');
for (const page of ['factory', 'lab', 'market', 'forum', 'shop', 'design', 'research'])
  assert.ok(action('go', page).rows.length);
for (const section of ['Офис', 'Финансы', 'Продвижение', 'Команда']) action('section', section);
const state = vm.runInContext('JSON.stringify(s)', ctx);
const saved = JSON.parse(state);
assert.equal(saved.products.length, 1);
assert.equal(saved.products[0].name, chipName);
assert.equal(saved.products[0].series, chipSeries);
assert.equal(saved.products[0].price, changedPrice);
assert.equal(action('load', state).hud[0].t, 'Orion');
const savedFront = front(action('launch', state), 'main', true);
assert.equal(savedFront.front.name, 'Orion');
const save = front(press(control(savedFront, 'front-save')), 'save', true);
const returnMain = front(press(control(save, 'front')), 'main', true);
const reset = front(press(control(returnMain, 'front-new')), 'reset', true);
assert.ok(control(reset, 'new'), 'new game requires a separate confirmation');
assert.equal(gameState().products[0].name, chipName);
const cancelReset = front(press(control(reset, 'front')), 'main', true);
const continued = press(control(cancelReset, 'front-play'));
assert.equal(continued.page, 'home');
assert.equal(continued.hud[0].t, 'Orion');
assert.equal(continued.sales.length, 1);
assert.equal(continued.sales[0].units, 0);

let factory = checkFrame(press(navControl(continued, 'factory')), 'factory');
const raisedPrice = Number((changedPrice + 0.25).toFixed(2));
factory = checkFrame(press(control(factory, 'price', saved.products[0].id + ',0.25')), 'factory');
assert.equal(gameState().products[0].price, raisedPrice);
factory = checkFrame(press(control(factory, 'price', saved.products[0].id + ',-0.25')), 'factory');
assert.equal(gameState().products[0].price, changedPrice);
factory = checkFrame(press(control(factory, 'fab', 1)), 'factory');
assert.equal(gameState().fab, 1);
assert.equal(control(factory, 'fab', 1).on, true);
factory = checkFrame(press(control(factory, 'fab', 0)), 'factory');
factory = checkFrame(press(control(factory, 'qty', '1000')), 'factory');
assert.equal(gameState().qty, 1000);
assert.equal(control(factory, 'qty', '1000').on, true);
checkFrame(press(control(factory, 'order', saved.products[0].id)), 'factory');
const queued = gameState();
const deliveryDay = queued.queue[0]?.end;
assert.ok(deliveryDay > queued.day, 'expected a delivery on the production queue');
for (let day = queued.day; day <= deliveryDay; day++) action('tick');
const product = gameState().products[0];
const report = action('go', 'home').sales[0];
assert.equal(report.name, chipName);
assert.equal(report.series, chipSeries);
assert.equal(report.price, changedPrice);
assert.equal(report.stock, product.stock);
assert.equal(report.units, product.sold);
assert.ok(report.units > 0);
assert.ok(report.points.every(Number.isFinite) && report.points.some((n) => n > 0));
let market = checkFrame(press(report), 'market');
const segment = cells(market).find((button) => button.a === 'm-segment' && !button.on);
market = checkFrame(press(segment), 'market');
assert.equal(gameState().market.segment, Number(segment.v));
assert.equal(control(market, 'm-segment', segment.v).on, true);
const historyBefore = Boolean(gameState().market.showHistory);
market = checkFrame(press(control(market, 'm-history')), 'market');
assert.equal(gameState().market.showHistory, !historyBefore);
assert.equal(control(market, 'm-history').on, !historyBefore);

let lab = checkFrame(press(navControl(market, 'lab')), 'lab');
lab = checkFrame(press(control(lab, 'l-tab', 'board')), 'lab');
lab = checkFrame(press(control(lab, 'l-route', 2)), 'lab');
assert.equal(gameState().products[0].lab.draft.route, 2);
assert.equal(control(lab, 'l-route', 2).on, true);
lab = checkFrame(press(control(lab, 'l-tab', 'sdk')), 'lab');
const sdkInput = control(lab, 'l-code');
assert.ok(sdkInput.edit);
const sdkCode = 'void main(void) {\n  gpio_mode(0, OUTPUT);\n  gpio_toggle(0);\n}';
lab = checkFrame(press(sdkInput, sdkCode), 'lab');
assert.equal(gameState().products[0].lab.code, sdkCode);
assert.equal(control(lab, 'l-code').v, sdkCode);
lab = checkFrame(press(control(lab, 'l-check')), 'lab');
assert.ok(lab.rows.some((row) => row.note?.includes('Проверка пройдена')));

const science = action('go', 'research').science;
assert.equal(science.rp, Math.floor(gameState().rp));
const memoryBranch = science.branches.find((branch) => branch.a === 'd-branch' && branch.v === 'memory');
const memory = press(memoryBranch).science;
assert.deepEqual(memory.branches.filter((branch) => branch.on).map((branch) => branch.v), ['memory']);
const firstMemoryCard = memory.cards.find((card) => card.action?.v === 'memory1');
assert.ok(firstMemoryCard?.title && firstMemoryCard.meta);
assert.ok(press(firstMemoryCard.action).science.active);
assert.equal(gameState().research.id, 'memory1');
front(press(control(action('go', 'menu'), 'front')), 'main', true);
console.log('Front, save reload, navigation, workshop, MCU creator, factory, market, lab, sales and science passed');

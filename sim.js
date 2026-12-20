// Daily simulation. Amounts in dollars, quantities in individual dies, day 0 = 2005-01-01.
const dateAt = (d) => new Date(Date.UTC(2005, 0, 1 + d)),
  year = (s) => dateAt(s.day).getUTCFullYear();
const skill = (s, role) => s.staff.reduce((v, w) => v + (w.role === role ? 1 + w.xp / 100 : 0), 0);
const issues = (p) => Lab.issues(p);
const roles = ['Инженер', 'Программист', 'Исследователь', 'Тестировщик', 'Маркетолог'];
const salaries = [1800, 1600, 1700, 1350, 1450];
const offices = ['Гараж', 'Мастерская', 'Инженерный центр', 'Технопарк'];
const fabs = [
  { name: 'Volna Fab', min: 130, capacity: 520, rate: 0.87, fee: 2200, delta: -4 },
  { name: 'Kumo Silicon', min: 65, capacity: 1150, rate: 1, fee: 3500, delta: 0 },
  { name: 'Atlas Foundry', min: 28, capacity: 2350, rate: 1.18, fee: 5500, delta: 3 },
];
function createGame(name, logo) {
  const s = {
    day: 0,
    cash: 85000,
    rep: 10,
    rp: 60,
    name,
    logo,
    products: [],
    tech: [],
    staff: [],
    equipment: 0,
    office: 0,
    promo: -1,
    debt: 0,
    negative: 0,
    queue: [],
    book: [],
    flow: {},
    contract: null,
    events: [],
    units: 0,
    record: 85000,
    hires: 0,
  };
  Market.init(s);
  return s;
}
function income(s, n, reason) {
  s.cash = Math.round((s.cash + n) * 100) / 100;
  s.flow[reason] = (s.flow[reason] || 0) + n;
}
function spend(s, n, reason) {
  if (!Number.isFinite(n) || n < 0 || s.cash < n) {
    notify('Недостаточно средств');
    return false;
  }
  income(s, -n, reason);
  return true;
}
function quote(s, p, i, n) {
  const f = fabs[i],
    setup = p.masks?.includes(i) ? 0 : Math.round(f.fee * (180 / p.spec.nm) ** 0.52);
  const shortage = (s.day + 17 * i) % 113 >= 96;
  const start = Math.max(s.day, ...s.queue.filter((q) => q.fab === i).map((q) => q.end));
  const end = start + 4 + Math.ceil(n / f.capacity) + (shortage ? 8 : 0);
  const good = Math.floor(n * Math.min(0.995, (p.stats.yield + f.delta) / 100));
  const total =
    setup + Math.ceil(((n * p.stats.cost * p.stats.yield) / 100) * f.rate * (shortage ? 1.12 : 1));
  return { fab: i, n, id: p.id, good, start, end, total, setup, shortage };
}
function order(s, p, i, n) {
  if (!p || !fabs[i] || fabs[i].min > p.spec.nm || ![1000, 5000, 10000, 25000, 50000].includes(n))
    return;
  const q = quote(s, p, i, n);
  if (!spend(s, q.total, 'Фабрики и оснастка')) return;
  if (q.setup) (p.masks ??= []).push(i);
  s.queue.push(q);
  notify('Партия принята • ' + (q.end - s.day) + ' дн. до поставки');
}
const overhead = (s) =>
  Math.round(
    (1200 +
      s.office * 950 +
      s.equipment * 220 +
      s.staff.reduce((a, w) => a + w.salary, 0) +
      s.debt * 0.012) /
      30,
  );
function advance(s) {
  if (s.over) return;
  s.day++;
  for (const w of s.staff) w.xp = Math.min(100, w.xp + 0.15);
  Design.tick(s);
  Lab.tick(s);
  for (const q of s.queue.filter((q) => q.end <= s.day)) {
    const p = s.products.find((p) => p.id === q.id);
    p.stock += q.good;
    p.scrap = (p.scrap || 0) + q.n - q.good;
    notify(p.name + ' • на склад поступило ' + q.good + ' шт.');
  }
  s.queue = s.queue.filter((q) => q.end > s.day);
  const prev = s.products.map((p) => ({stock:p.stock, sold:p.sold || 0}));
  Market.tick(s);
  const units = s.market.shares[0];
  s.units += units;
  if (units) s.rep = Math.min(100, s.rep + Math.min(0.08, units * 0.00022));
  s.products.forEach((p, i) => {
    if (prev[i].stock && !p.stock) notify(p.name + ' • склад пуст');
    const points = (p.salesDays ??= []);
    points.push(Math.max(0, (p.sold || 0) - prev[i].sold));
    if (points.length > 12) points.shift();
  });
  if (s.contract) {
    const c = s.contract;
    c.left -= units;
    if (c.left <= 0) {
      income(s, c.reward, 'Премии за контракты');
      s.rep = Math.min(100, s.rep + 2);
      notify('Контракт выполнен • +$' + c.reward);
      s.contract = null;
    } else if (s.day >= c.end) {
      income(s, -c.fine, 'Неустойка');
      notify('Контракт сорван • −$' + c.fine);
      s.contract = null;
    }
  }
  income(s, -overhead(s), 'Офис, зарплаты и проценты');
  if (s.day % 30 === 0) {
    s.book.unshift({ day: s.day, flow: s.flow, cash: s.cash });
    s.book.length = Math.min(24, s.book.length);
    s.flow = {};
  }
  s.negative = s.cash < 0 ? s.negative + 1 : 0;
  if (s.negative === 1) notify('Убытки! 30 дней до банкротства. Проверьте кредит.');
  if (s.negative >= 30) {
    s.over = true;
    notify('Компания обанкротилась');
  }
  if (!s.won && s.units >= 1000000 && s.rep >= 80 && s.cash >= 1000000) {
    s.won = true;
    notify('Миллион чипов! Компания стала мировым лидером.');
  }
  s.record = Math.max(s.record, s.cash);
}
function manage(s, a, v) {
  const i = Number(v),
    p = s.products.find((x) => x.id === i);
  switch (a) {
    case 'hire':
      if (s.staff.length >= 2 + s.office * 4) return notify('Сначала расширьте офис');
      if (roles[i] && spend(s, 600, 'Подбор персонала'))
        s.staff.push({
          role: roles[i],
          salary: salaries[i],
          xp: 0,
          name: [
            'Илья',
            'Анна',
            'Марк',
            'Лия',
            'Данил',
            'Олег',
            'Соня',
            'Ян',
            'Ника',
            'Лев',
            'Алла',
            'Глеб',
            'Макс',
            'Эмма',
          ][s.hires++ % 14],
        });
      break;
    case 'fire':
      s.staff.splice(i, 1);
      break;
    case 'office':
      if (s.office < 3 && spend(s, 18000 * 3 ** s.office, 'Переезд')) s.office++;
      break;
    case 'equip':
      if (s.equipment < 3 && spend(s, 5500 * 3 ** s.equipment, 'Оборудование')) s.equipment++;
      break;
    case 'promo':
      if (s.promo <= s.day && spend(s, 2300, 'Реклама')) s.promo = s.day + 30;
      break;
    case 'borrow':
      if (s.debt < 100000) {
        income(s, 25000, 'Получено в кредит');
        s.debt += 25000;
      }
      break;
    case 'repay':
      if (s.debt && spend(s, 25000, 'Возврат кредита')) s.debt -= 25000;
      break;
    case 'contract':
      if (!s.contract) s.contract = { left: i, end: s.day + 30, reward: i * 0.75, fine: i * 0.3 };
      break;
    case 'order':
      order(s, p, s.fab ?? 0, s.qty || 5000);
      break;
    case 'fab':
      s.fab = i;
      break;
    case 'qty':
      s.qty = i;
      break;
    case 'product':
      s.selected = i;
      break;
    case 'price': {
      const [id, delta] = v.split(',').map(Number),
        x = s.products.find((p) => p.id === id);
      x.price = Math.max(0.25, Math.round((x.price + delta) * 100) / 100);
      break;
    }
  }
}

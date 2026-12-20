const pages = {
  home: 'Офис',
  design: 'Разработка',
  factory: 'Фабрики',
  research: 'Наука',
  lab: 'Лаборатория',
  market: 'Рынок',
  shop: 'JadePort',
  forum: 'Форум',
  company: 'Компания',
};
function nextStop(s) {
  return Math.min(
    s.day + 30,
    ...[s.development, s.research, s.contract, ...s.queue, ...s.products.map((p) => p.lab?.job)]
      .filter(Boolean)
      .map((j) => j.end),
  );
}
const logos = ['bolt', 'mountain', 'orbit', 'wave', 'design'];
let s = null,
  page = 'title',
  speed = 0,
  logo = 0,
  company = 'Vector Labs',
  message = '',
  rows = [],
  reset = false;
function money(n) {
  return (
    (n < 0 ? '−' : '') +
    '$' +
    Math.abs(n)
      .toFixed(Math.abs(n) < 100 ? 2 : 0)
      .replace(/\B(?=(\d{3})+(?!\d))/g, ' ')
  );
}
function dateLabel(d) {
  const a = dateAt(d);
  return (
    a.getUTCDate() +
    ' ' +
    'янв фев мар апр май июн июл авг сен окт ноя дек'.split(' ')[a.getUTCMonth()] +
    ' ' +
    year({ day: d })
  );
}
function b(t, a, v = '', on = false, icon = '') {
  return { t: String(t), a, v: String(v), on: !!on, icon };
}
function input(label, value, a) {
  return { ...b(label + '   /   ' + String(value).split('\n')[0], a, value), edit: label };
}
function row(...cells) {
  rows.push(cells.map((x) => (typeof x === 'object' && x !== null ? x : { t: String(x) })));
}
function note(text) {
  rows.push({ note: String(text) });
}
function title(text) {
  rows.push({ title: String(text) });
}
function plot(values) {
  rows.push({ plot: values });
}
function notify(t) {
  message = t;
  if (s) {
    s.events.unshift({ day: s.day, text: t });
    s.events.length = Math.min(40, s.events.length);
  }
}
function go(next) {
  page = next;
  reset = true;
  if (['menu', 'reset'].includes(next)) speed = 0;
}
function act(a, v) {
  if (a === 'load') {
    s = JSON.parse(v);
    go(s ? 'home' : 'title');
    return;
  }
  if (!s) {
    if (a === 'logo') logo = +v;
    if (a === 'name') company = v.slice(0, 24);
    if (a === 'start') {
      if (!company.trim()) return notify('Введите название компании');
      s = createGame(company.trim(), logo);
      speed = 1;
      go('home');
    }
    return;
  }
  if (a === 'new') {
    s = null;
    speed = 0;
    company = 'Vector Labs';
    logo = 0;
    return go('title');
  }
  if (s.over) return;
  if (a === 'tick') {
    advance(s);
    if (s.over) speed = 0;
    return;
  }
  if (a === 'time') {
    speed = +v;
    return;
  }
  if (a === 'go') {
    if (page === 'home' && v === 'lab' && s.products.length) {
      const p = s.products.at(-1);
      s.labProduct = p.id;
      if (!p.sdk) Lab.action(s, 'l-tab', 'sdk');
    }
    return go(v);
  }
  if (a === 'skip') {
    speed = 0;
    const end = nextStop(s);
    while (!s.over && s.day < end) {
      advance(s);
      if (s.negative || s.events[0]?.day === s.day) break;
    }
    return;
  }
  if (a === 'section') {
    s.section = v;
    return go('company');
  }
  if (a === 'mute') {
    s.muted = !s.muted;
    return;
  }
  reset = ['d-step', 'd-start', 'd-branch', 'l-tab', 'l-product'].includes(a);
  if (a === 'revise')
    Design.revise(
      s,
      s.products.find((p) => p.id === +v),
    );
  else if (a.startsWith('d-')) Design.action(s, a, v);
  else if (a.startsWith('m-')) Market.action(s, a, v);
  else if (a.startsWith('l-')) Lab.action(s, a, v);
  else manage(s, a, v);
}
function workshop(s) {
  const p = s.products.at(-1);
  const eta = s.queue.reduce((next, order) => Math.min(next, order.end), Infinity);
  const days = (end) => Math.max(0, end - s.day) + ' дн.';
  const station = (v, sub) => ({ t: pages[v], a: 'go', v, icon: v, sub });
  return {
    stations: [
      station('design', s.development ? 'В работе · ' + days(s.development.end) : p ? 'Новая модель' : 'Первый чип'),
      station('lab', !p ? 'Нет чипов' : p.lab?.job ? 'В работе · ' + days(p.lab.job.end) : p.sdk ? 'SDK готов' : 'Нужен SDK'),
      station('factory', Number.isFinite(eta) ? 'Поставка · ' + days(eta) : p ? 'Заказ партий' : 'Нет чипов'),
      station('research', s.research ? 'В работе · ' + days(s.research.end) : 'Очки: ' + Math.floor(s.rp)),
      station('market', p ? 'Продано за день: ' + (s.market?.shares?.[0] ?? 0) : 'Анализ рынка'),
      station('company', s.negative ? 'Риск банкротства' : 'Команда: ' + (s.staff.length + 1)),
    ],
  };
}
function screen() {
  if (s.over) {
    title('Банкротство');
    note('30 дней в минусе. Продано ' + s.units + ' шт. Лучший баланс ' + money(s.record));
    return row(b('Новая компания', 'new'));
  }
  switch (page) {
    case 'home': {
      const p = s.products.at(-1),
        dev = s.development,
        q = [...s.queue].sort((a, b) => a.end - b.end)[0];
      const [target, text] = s.negative
        ? ['company', 'До банкротства ' + (30 - s.negative) + ' дн.']
        : dev
          ? ['design', dev.name + ' · ' + (dev.end - s.day) + ' дн.']
          : !p
            ? ['design', 'Создать первый MCU']
            : q
              ? ['factory', 'Поставка через ' + (q.end - s.day) + ' дн.']
              : !p.stock
                ? ['factory', 'Заказать партию']
                : !p.sdk
                  ? ['lab', 'Выпустить SDK']
                  : ['market', 'Продано за день · ' + s.market.shares[0]];
      row(
        b(offices[s.office] + ' · ' + (s.staff.length + 1), 'go', 'company'),
        b('Вперёд до ' + (nextStop(s) - s.day) + ' дн.  »', 'skip'),
        b(text, s.negative ? 'section' : 'go', s.negative ? 'Финансы' : target, true),
        b('', 'go', 'design', false, 'design'),
        b('', 'go', 'lab', false, 'lab'),
      );
      if (s.research)
        row(b(s.research.name + ' · ' + (s.research.end - s.day) + ' дн.', 'go', 'research'));
      break;
    }
    case 'menu':
      title('MCU TYCOON  /  ' + s.name);
      row(
        b('В офис', 'go', 'home', true),
        b(s.muted ? 'Включить звук' : 'Выключить звук', 'mute'),
        b('Начать заново', 'go', 'reset'),
      );
      note(
        (s.won ? 'Цель достигнута! ' : 'Цель компании · ') +
          '1 000 000 проданных чипов, $1 000 000 на счёте и 80 репутации. Продано ' +
          s.units +
          ' шт.',
      );
      note(
        'Создайте MCU, запустите разработку на пятом шаге и закажите партию. Продажи начнутся после поставки.',
      );
      title('Журнал событий');
      s.events.forEach((e) => note(dateLabel(e.day) + '   /   ' + e.text));
      break;
    case 'reset':
      title('Удалить компанию и весь прогресс?');
      row(b('Отмена', 'go', 'menu', true), b('Удалить и начать заново', 'new'));
      break;
    case 'factory':
      factoryView(s);
      break;
    case 'company':
      companyView(s);
      break;
    case 'lab':
      Lab.view(s);
      break;
    case 'research':
    case 'design':
      Design.view(s, page);
      break;
    default:
      Market.view(s, page);
  }
}
function run(a, v) {
  rows = [];
  message = '';
  reset = false;
  act(a, v);
  const out = { page, speed, reset, rows, office: s?.office || 0, muted: !!s?.muted };
  if (!s) {
    row(input('Название', company, 'name'));
    row(...logos.map((k, i) => b('', 'logo', i, i === logo, k)));
    row(b('Основать компанию', 'start', '', true));
  } else {
    out.hud = [
      page === 'home'
        ? b(s.name, 'go', 'company', false, logos[s.logo])
        : b(pages[page] || 'Меню', 'go', 'home', false, 'back'),
      b(money(s.cash), 'section', 'Финансы', false, 'cash'),
      b(Math.floor(s.rp), 'go', 'research', false, 'research'),
      b(Math.floor(s.rep), 'go', 'market', false, 'star'),
      b(dateLabel(s.day), 'go', 'menu'),
      ...[0, 1, 2, 4].map((n) => b(n ? '×' + n : '', 'time', n, n === speed, n ? '' : 'pause')),
      b('', 'go', 'menu', false, 'menu'),
    ];
    out.nav = Object.keys(pages).map((k) => b(pages[k], 'go', k, k === page, k));
    screen();
    if (s.over) out.page = 'over';
    else if (page === 'home') out.workshop = workshop(s);
  }
  out.message = message;
  return JSON.stringify(out);
}

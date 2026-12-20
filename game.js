const esc = (x) =>
  String(x).replace(
    /[&<>"']/g,
    (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[c],
  );
const money = (n) =>
  (n < 0 ? '−' : '') +
  '$' +
  Math.abs(n).toLocaleString('ru-RU', { maximumFractionDigits: Math.abs(n) < 100 ? 2 : 0 });
const dateLabel = (d) =>
  dateAt(d)
    .toLocaleDateString('ru-RU', { timeZone: 'UTC', day: '2-digit', month: 'short', year: 'numeric' })
    .replace(' г.', '');
function button(html, a, v = '', cls = '', title = '') {
  return `<button type="button" class="${cls}" data-action="${esc(a)}" data-arg="${esc(v)}" ${title ? 'aria-label="' + esc(title) + '" title="' + esc(title) + '"' : ''}>${html}</button>`;
}
const btn = (label, a, v, cls) => button(esc(label), a, v, cls);
let s = FIXED_SEED ? null : saved.get('state', null),
  page = s ? 'home' : 'title',
  speed = 0,
  logo = 0,
  toastTimer,
  company = 'Vector Labs',
  lastSpeed = 1;
function save() {
  if (s && !FIXED_SEED) saved.set('state', s);
}
function notify(t) {
  if (s) {
    s.events.unshift({ day: s.day, text: t });
    s.events.length = Math.min(40, s.events.length);
  }
  $('toast').textContent = t;
  $('toast').classList.add('show');
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => $('toast').classList.remove('show'), 2900);
}
function title() {
  return `<div class="intro"><div class="brand"><span>MCU</span> TYCOON</div>
 <div class="startbox"><h2>Новая компания</h2>
 <label>Название<input id="company" maxlength="24" autocomplete="off" value="${esc(company)}"></label>
 <div>Логотип</div><div class="logos">${logos.map((x, i) => button(icon(x), 'logo', i, logo === i ? 'picked' : '', ['Молния', 'Вершины', 'Кристалл', 'Импульс', 'Чип'][i])).join('')}</div>
 ${btn('Основать компанию  →', 'start', '', 'primary start')}<div class="seed">Январь 2005 <b>•</b> Капитал $85 000</div></div></div>`;
}
// Preserve tap targets, scroll positions and editors while a day rolls over.
function refresh(el, html) {
  if (!rolling) {
    el.innerHTML = html;
    return;
  }
  const temp = document.createElement('template');
  temp.innerHTML = html;
  function patch(parent, next) {
    [...next.childNodes].forEach((node, i) => {
      const old = parent.childNodes[i];
      if (!old) return parent.append(node.cloneNode(true));
      if (old.isEqualNode(node)) return;
      if (old.nodeName !== node.nodeName || node.nodeType !== 1 || node.tagName === 'svg')
        return old.replaceWith(node.cloneNode(true));
      for (const a of [...old.attributes]) if (!node.hasAttribute(a.name)) old.removeAttribute(a.name);
      for (const a of node.attributes)
        if (old.getAttribute(a.name) !== a.value) old.setAttribute(a.name, a.value);
      patch(old, node);
    });
    while (parent.childNodes.length > next.childNodes.length) parent.lastChild.remove();
  }
  patch(el, temp.content);
}
let rolling = false;
function hud() {
  const stat = (key, text, a, v) =>
    button(icon(key) + '<span>' + esc(text) + '</span>', a, v, 'stat ' + key);
  refresh(
    $('hud'),
    (page === 'design' || page === 'lab'
      ? button(icon('back'), 'go', 'home', 'back', 'В офис')
      : button(
          icon(logos[s.logo]) + '<span>' + esc(s.name) + '</span>',
          'go',
          'company',
          'identity',
          'Компания',
        )) +
      stat('cash', money(s.cash), 'section', 'Финансы') +
      stat('star', s.rep.toFixed(1), 'go', 'market') +
      stat('research', Math.floor(s.rp), 'go', 'research') +
      '<div class="clock">' +
      icon('date') +
      dateLabel(s.day) +
      '</div><div class="speed">' +
      [0, 1, 2, 4]
        .map((x) =>
          button(
            x ? '×' + x : icon('pause'),
            'time',
            x,
            x === speed ? 'active' : '',
            x ? 'Скорость ×' + x : 'Пауза',
          ),
        )
        .join('') +
      '</div>' +
      button(icon('menu'), 'go', 'menu', 'settings', 'Меню'),
  );
}
function nextStop(s) {
  return Math.min(
    s.day + 30,
    ...[s.development, s.research, s.contract, ...s.queue, ...s.products.map((p) => p.lab?.job)]
      .filter(Boolean)
      .map((j) => j.end),
  );
}
function home() {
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
              : ['market', 'Продажи за день: ' + s.market.shares[0]];
  return `<div class="sun"></div>${btn('Вперёд до ' + (nextStop(s) - s.day) + ' дн. »', 'skip', '', 'tag skip')}<div class="officeName">${button(icon('home') + offices[s.office] + ' · ' + (s.staff.length + 1), 'go', 'company', 'tag')}${s.research ? btn(s.research.name + ' · ' + (s.research.end - s.day) + ' дн.', 'go', 'research', 'tag') : ''}</div>
 <div class="beacons">${button(icon('design'), 'go', 'design', 'pin pc', 'Разработка')}${button(icon('lab'), 'go', 'lab', 'pin bench', 'Лаборатория')}</div>
 <div class="mission">${button(icon(target) + esc(text) + ' <span>›</span>', s.negative ? 'section' : 'go', s.negative ? 'Финансы' : target, 'quest')}</div>
 ${s.units ? btn('Продано ' + s.units.toLocaleString('ru-RU') + ' шт.', 'go', 'market', 'sales tag') : ''}`;
}
function menu() {
  return `<div class="grid"><section class="panel list"><h2>MCU Tycoon</h2>
 <div class="row">${btn('В офис', 'go', 'home', 'primary')}${btn(_muted ? 'Включить звук' : 'Выключить звук', 'mute')}${document.fullscreenEnabled ? btn(document.fullscreenElement ? 'Выйти из полного экрана' : 'На весь экран', 'full') : ''}</div>
 <h3>${s.won ? 'Цель достигнута!' : 'Цель компании'}</h3>
 Продать 1 000 000 чипов, накопить $1 000 000 и получить 80 репутации. Продано ${s.units.toLocaleString('ru-RU')} шт.
 <p>Начните с разработки. Базовый проект можно сразу отправить в работу на пятом шаге. Включите ×4, дождитесь готовности и закажите 10 000 штук на фабрике. Поставки сразу поступают в продажу.</p>
 <p>Следите за запасами. В лаборатории проверяйте жалобы с форума, выпускайте SDK и платы. Очки науки начисляются каждый день.</p>
 <small>Пробел или P — пауза, Esc — назад. Игра сохраняется автоматически в этом браузере.</small>
 ${btn('Начать заново', 'go', 'reset', 'danger')}</section><section class="panel list"><h3>Журнал событий</h3>${s.events.map((e) => '<div><small>' + dateLabel(e.day) + '</small> · ' + esc(e.text) + '</div>').join('') || 'Здесь появятся новости компании.'}</section></div>`;
}
function content() {
  if (s.over)
    return (
      '<div class="panel list"><h2>Банкротство</h2>Компания провела 30 дней в минусе. Продано ' +
      s.units +
      ' микроконтроллеров. Лучший баланс ' +
      money(s.record) +
      btn('Новая компания', 'new', '', 'primary') +
      '</div>'
    );
  switch (page) {
    case 'home':
      return home();
    case 'menu':
      return menu();
    case 'reset':
      return (
        '<section class="panel list"><h2>Удалить текущую компанию?</h2>Прогресс будет потерян.<div class="row">' +
        btn('Отмена', 'go', 'menu', 'primary') +
        btn('Удалить и начать заново', 'new', '', 'danger') +
        '</div></section>'
      );
    case 'factory':
      return factoryView(s);
    case 'company':
      return companyView(s);
    case 'lab':
      return Lab.view(s);
    case 'research':
    case 'design':
      return Design.view(s, page);
    default:
      return Market.view(s, page);
  }
}
function render(top = false) {
  $('world').className = s?.office ? 'expanded' : '';
  document.body.dataset.page = page;
  const view = $('view'),
    old = top ? 0 : view.scrollTop;
  document.body.className = !s ? 'title' : s.over ? 'over' : page === 'home' ? 'home' : 'inside';
  if (!s) {
    view.innerHTML = title();
    return;
  }
  hud();
  if (!rolling)
    $('nav').innerHTML = Object.entries(pages)
      .map(([key, label]) =>
        button(icon(key) + '<span>' + label + '</span>', 'go', key, page === key ? 'here' : '', label),
      )
      .join('');
  refresh(view, page === 'home' && !s.over ? content() : '<div class="wrap">' + content() + '</div>');
  view.scrollTop = old;
}
function go(next) {
  $('toast').classList.remove('show');
  page = next;
  if (next === 'menu' || next === 'reset') speed = 0;
  render(true);
  if (!matchMedia('(prefers-reduced-motion: reduce)').matches)
    $('view').animate([{ opacity: 0.65 }, { opacity: 1 }], { duration: 150 });
}
function setSpeed(n) {
  speed = n;
  if (n) lastSpeed = n;
  hud();
}
function act(a, v) {
  if (a === 'logo') {
    logo = +v;
    return render();
  }
  if (a === 'start') {
    if (!company.trim()) return notify('Введите название компании');
    s = createGame(company.trim(), logo);
    speed = 1;
    go('home');
    save();
    return;
  }
  if (a === 'new') {
    if (!FIXED_SEED) saved.remove('state');
    s = null;
    speed = 0;
    company = 'Vector Labs';
    logo = 0;
    return go('title');
  }
  if (!s || s.over) return;
  if (a === 'time') return setSpeed(+v);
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
    return render();
  }
  if (a === 'section') {
    s.section = v;
    return go('company');
  }
  if (a === 'mute') {
    _muted = !_muted;
    saved.set('muted', _muted);
  } else if (a === 'full') {
    (document.fullscreenElement
      ? document.exitFullscreen()
      : document.documentElement.requestFullscreen()
    ).catch(() => notify('Полноэкранный режим недоступен'));
  } else if (a === 'revise')
    Design.revise(
      s,
      s.products.find((p) => p.id === +v),
    );
  else if (a.startsWith('d-')) Design.action(s, a, v);
  else if (a.startsWith('m-')) Market.action(s, a, v);
  else if (a.startsWith('l-')) Lab.action(s, a, v);
  else manage(s, a, v);
  if (!speed && ['order', 'd-start', 'd-research', 'l-start'].includes(a) && s.events[0]?.day === s.day)
    $('toast').textContent += ' · Пауза';
  render(['d-step', 'd-start', 'd-branch', 'l-tab', 'l-product'].includes(a));
}
document.addEventListener('click', (e) => {
  const b = e.target.closest('[data-action]');
  if (!b) return;
  _unlockSound();
  sound(460, 0.08, 'triangle', 720, 0.065);
  act(b.dataset.action, b.dataset.arg);
  save();
});
document.addEventListener('input', (e) => {
  if (e.target.id === 'company') company = e.target.value;
  else if (s) {
    Lab.input(s, e.target);
    save();
  }
});
document.addEventListener('change', save);
document.addEventListener('fullscreenchange', () => render());
document.addEventListener('keydown', (e) => {
  if (e.target.matches('textarea,input,select')) {
    if (e.key === 'Enter' && !s) act('start');
    if (e.key === 'Escape') e.target.blur();
    return;
  }
  if (!s) {
    if (['Space', 'Enter'].includes(e.code)) act('start');
    else if (e.code === 'Escape' && history.length > 1) history.back();
    return;
  }
  if (e.repeat || s.over) return;
  if (e.code === 'Escape' && page !== 'home') return go('home');
  if (['Space', 'KeyP', 'Escape'].includes(e.code)) {
    e.preventDefault();
    setSpeed(speed ? 0 : lastSpeed);
  }
  if (['Digit1', 'Digit2', 'Digit4'].includes(e.code)) setSpeed(+e.key);
  if (e.code === 'KeyQ' && !speed && history.length > 1) history.back();
});
addEventListener('pagehide', save);
document.addEventListener('visibilitychange', () => {
  if (document.hidden && s) {
    setSpeed(0);
    save();
  }
});
let prev = performance.now(),
  acc = 0;
function frame(now) {
  const dt = Math.min(0.2, (now - prev) / 1000);
  prev = now;
  if (s && speed && !s.over && !document.hidden) {
    acc += dt * speed;
    if (acc >= 1) {
      acc -= 1;
      advance(s);
      save();
      rolling = true;
      if (s.over) {
        speed = 0;
        render(true);
      } else if (
        document.activeElement.matches('input,select,textarea') ||
        (page === 'design' && !s.development && !s.lastDesign) ||
        page === 'menu'
      )
        hud();
      else render();
      rolling = false;
    }
  }
  requestAnimationFrame(frame);
}
render();
requestAnimationFrame(frame);

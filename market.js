const Market = (() => {
  // Daily potential customers, typical unit budget and technical priorities.
  const segments = [
    ['Радиолюбители', 620, 4.5, 12, 30, 'gpio', 'Доступная цена и GPIO'],
    ['Образование', 460, 5, 10, 30, 'board', 'Документация и отладочная плата'],
    ['IoT', 280, 8, 30, 12, 'wireless', 'Радиоинтерфейсы и энергосбережение'],
    ['Робототехника', 290, 10, 48, 50, 'pwm', 'ШИМ и производительность'],
    ['Промышленная автоматизация', 370, 13, 32, 60, 'adc', 'Надёжность и измерительные каналы'],
    ['Автомобильная электроника', 240, 15, 48, 65, 'can', 'CAN и надёжность'],
    ['Бытовая техника', 730, 3.5, 8, 40, 'gpio', 'Низкая цена в серии'],
    ['Носимая электроника', 160, 8, 20, 7, 'bt', 'Bluetooth и малое потребление'],
  ];
  const makers = [
    ['Pin Valley', 'PV', 'Любительские наборы'],
    ['Lumen Logic', 'LL', 'Учебные комплекты'],
    ['Haiyun Micro', 'HY', 'Китай · недорогая радиосвязь'],
    ['Gearwell', 'GW', 'Быстрые ядра'],
    ['Fjord Controls', 'FC', 'Надёжная периферия'],
    ['Strada Works', 'SW', 'Автомобильные шины'],
    ['Jinhe Semi', 'JH', 'Китай · большие дешёвые партии'],
    ['Mica Devices', 'MD', 'Экономичные чипы'],
  ];
  const channels = ['Все', 'Рынок', 'Проекты', 'Поддержка', 'Библиотеки'];
  const handles = [
    'lena_io',
    'radio.andrey',
    'volt_ivan',
    'bytepilot',
    'nina_lab',
    'tim_pwm',
    'solderfox',
    'marina_dev',
  ];
  const cap = (v, lo, hi) => Math.max(lo, Math.min(v, hi));
  const pct = (v) => (100 * v).toFixed(1) + '%';
  const price = (v) => '$' + Number(v).toFixed(2);
  const active = (s) => s.products.filter((p) => Number.isFinite(p.release) && p.release <= s.day);
  function post(s, channel, author, message, product = null) {
    const m = s.market;
    m.posts.unshift({ id: ++m.serial, day: s.day, channel, author, message, product, answer: '' });
    if (m.posts.length > 55) m.posts.pop();
  }
  function rivalChip(i, gen, day, boost = 1) {
    const [, d, budget, perf, power, feature] = segments[i];
    const cost = budget * (i === 6 ? 0.24 : 0.34) * (1 + 0.025 * Math.min(gen, 24));
    const spec = { gpio: 14, pwm: 2, adc: 2, can: false, bt: false, wifi: false };
    if (feature === 'wireless') spec.zigbee = true;
    else if (feature !== 'board') spec[feature] = ['gpio', 'pwm', 'adc'].includes(feature) ? 16 : true;
    return {
      name: makers[i][1] + '-' + String(100 + gen * 20 + i),
      release: day,
      price: budget * 0.86,
      stock: d * 12,
      sold: 0,
      spec,
      docs: i === 1 ? 4 : 2,
      sdk: 2,
      board: i === 1,
      stats: {
        cost,
        perf: perf * (0.85 + 0.18 * gen) * boost,
        power: power / (1 + 0.08 * gen),
        reliability: 82 + i,
      },
    };
  }
  function init(s) {
    if (s.market) return;
    s.market = {
      serial: 0,
      posts: [],
      history: [],
      demand: segments.map((a) => a[1]),
      shares: Array(9).fill(0),
      rivals: makers.map((_, i) => ({
        i,
        cash: 26000,
        rep: 32 + i,
        gen: 0,
        research: 0,
        next: 11 + i * 3,
        chip: rivalChip(i, 0, s.day),
      })),
      listings: [],
      seen: {},
      segment: 0,
      channel: 'Все',
      shopFilter: 'Все',
    };
    post(
      s,
      'Проекты',
      'lena_io',
      'Собираю учебный стенд с датчиком температуры. Ищу недорогой MCU с понятными схемами.',
    );
    for (const r of s.market.rivals)
      listing(s, 'Оригинал', r.chip.name, makers[r.i][0], r.chip.price, 0.92, r.i);
    listing(s, 'Компонент', 'Стабилизатор 3,3 В', 'Jade Parts', 0.32, 0.87, 3);
    listing(s, 'Компонент', 'Кварц 16 МГц', 'River Components', 0.18, 0.91, 2);
  }
  function listing(s, type, name, seller, value, quality, seed, pid = null) {
    const m = s.market;
    m.listings.unshift({
      id: ++m.serial,
      type,
      name,
      seller,
      value,
      quality,
      delivery: 0.6 + (seed % 5) * 0.48,
      orders: 0,
      samples: 0,
      pid,
      review:
        quality > 0.85
          ? 'Маркировка и параметры совпали.'
          : quality > 0.65
            ? 'Для макетов годится.'
            : 'У партии большой разброс параметров.',
    });
    // Retire obsolete rival lots first, keeping components and player ecosystems available.
    if (m.listings.length > 90) {
      const current = new Set(m.rivals.map((r) => r.chip.name));
      const obsolete = m.listings.findLastIndex(
        (l) => l.type === 'Оригинал' && l.pid == null && !current.has(l.name),
      );
      if (obsolete >= 0) m.listings.splice(obsolete, 1);
    }
  }
  function demand(s, i) {
    const age = (s.day - 1) / 365;
    return Math.round(
      segments[i][1] *
        (1 + 0.17 * Math.sin(s.day / (17 + i) + i)) *
        (1 + 0.07 * Math.sin(s.day / 5 + i * 0.7)) *
        Math.min(4, 1 + Math.max(0, age) * ([2, 7].includes(i) ? 0.2 : 0.055)),
    );
  }
  function appeal(p, rep, i, day, community) {
    const [, , budget, perf, power, feature] = segments[i],
      st = p.stats;
    const fit =
      feature === 'board'
        ? !!p.board
        : feature === 'wireless'
          ? !!(p.spec.wifi || p.spec.bt || p.spec.zigbee)
          : !!p.spec[feature];
    const perfRatio = st.perf / (perf * (1 + (Math.max(0, day) / 365) * 0.12));
    return Math.max(
      0.01,
      (fit ? 1.4 : 0.56) *
        cap(perfRatio, 0.28, 1.7) ** 0.45 *
        cap(power / Math.max(0.1, st.power), 0.2, 2) ** (i === 7 || i === 2 ? 0.72 : 0.17) *
        cap(budget / Math.max(0.1, p.price), 0.05, 3) ** (i === 6 || i === 0 ? 1.75 : 1.12) *
        (0.5 +
          p.docs * (i === 1 ? 0.2 : 0.075) +
          p.sdk * 0.09 +
          (p.drivers || 0) * 0.035 +
          (p.libs || 0) * 0.04 +
          (p.board ? 0.13 : 0)) *
        cap(st.reliability / 90, 0.2, 1.2) ** (i === 4 || i === 5 ? 3 : 1) *
        (0.75 + rep / 100) *
        cap(1 - (day - p.release) / 1700, 0.35, 1) *
        community,
    );
  }
  function ecosystem(s, p) {
    const m = s.market;
    if (!m.seen[p.id]) {
      m.seen[p.id] = { forum: 0, board: false, clone: false, announce: false };
      listing(s, 'Оригинал', p.name, s.name, p.price, 0.94, 1, p.id);
      post(
        s,
        'Рынок',
        'radio.andrey',
        'В каталоге появился ' + p.name + '. Кто уже пробовал его периферию?',
        p.id,
      );
    }
    const e = m.seen[p.id];
    if (p.sold >= 650 && !e.board) {
      e.board = true;
      listing(s, 'Сторонняя плата', 'MiniKit · ' + p.name, 'Lotus Boards', p.price + 4, 0.92, 2, p.id);
      listing(s, 'Модуль', 'CoreModule · ' + p.name, 'Pearl Modules', p.price + 2, 0.88, 3, p.id);
      post(
        s,
        'Проекты',
        'nina_lab',
        'Спаяла регистратор на MiniKit с ' + p.name + '. Выложила схему питания и список деталей.',
        p.id,
      );
    }
    if (p.sold >= 1500 && !e.clone) {
      e.clone = true;
      listing(s, 'Дешёвый аналог', 'HY Basic · ' + p.name, makers[2][0], p.price * 0.69, 0.76, 4, p.id);
      listing(
        s,
        'Совместимый клон',
        'JH Compat · ' + p.name,
        makers[6][0],
        p.price * 0.62,
        0.7,
        1,
        p.id,
      );
      listing(s, 'Подделка', p.name + ' / OEM', 'Night Reel', p.price * 0.39, 0.43, 2, p.id);
      post(
        s,
        'Рынок',
        'solderfox',
        'У ' + p.name + ' появились дешёвые копии. На моём образце ток сна отличается от паспорта.',
        p.id,
      );
    }
    return e;
  }
  function supply(s, r, products) {
    const i = r.i,
      m = s.market;
    const researchBudget = Math.min(Math.max(r.cash - 3000, 0) * 0.012, 54 + 12 * i);
    r.cash -= researchBudget;
    r.research += researchBudget / (33 + i * 2);
    if (r.research >= 105 + i * 4 + r.gen * 28 && r.cash > 6000) {
      const next = rivalChip(i, r.gen + 1, s.day);
      next.stock = 0;
      r.shipment = null;
      r.cash -= 3400;
      r.research = 0;
      r.gen++;
      r.chip = next;
      listing(s, 'Оригинал', next.name, makers[i][0], next.price, 0.9, i);
      post(
        s,
        'Рынок',
        handles[i],
        makers[i][0] +
          ' выпустила ' +
          next.name +
          '. Сравниваю производительность с предыдущим поколением.',
      );
    }
    const p = r.chip;
    if (s.day >= r.next) {
      const alternatives = products.filter(
        (q) => q.stock > 0 && appeal(q, s.rep, i, s.day, 1) > appeal(p, r.rep, i, s.day, 1) * 0.65,
      );
      const target = alternatives.length
        ? Math.min(segments[i][2], ...alternatives.map((q) => q.price * 1.07))
        : segments[i][2] * (p.stock < 300 ? 1.03 : 0.94);
      p.price = +cap(0.55 * p.price + 0.45 * target, p.stats.cost * 1.09, segments[i][2] * 1.4).toFixed(
        2,
      );
      r.next = s.day + 8 + i;
    }
    // Competitors finance inventory in advance and wait for their foundry.
    if (r.shipment && r.shipment.end <= s.day) {
      p.stock += r.shipment.good;
      r.shipment = null;
    }
    if (!r.shipment && p.stock < m.demand[i] * 6) {
      const shortage = (s.day + 17 * (i % 3)) % 113 >= 96;
      const unit = p.stats.cost * (shortage ? 1.12 : 1);
      const qty = Math.max(0, Math.floor(Math.min(12000, m.demand[i] * 12, (r.cash - 150) / unit)));
      if (qty > 0) {
        r.cash -= qty * unit + 150;
        r.shipment = {
          good: Math.floor(qty * (0.92 + 0.01 * (i % 4))),
          end: s.day + 3 + Math.ceil(qty / 2300) + (shortage ? 8 : 0),
        };
      }
    }
    r.cash -= 30 + i * 4;
    if (r.cash < -1200) {
      r.cash += 7000;
      r.debt = (r.debt || 0) + 7000;
      r.rep = Math.max(8, r.rep - 4);
    }
    if (r.debt) {
      r.cash -= (r.debt * 0.012) / 30;
      if (r.cash > r.debt + 9000) {
        r.cash -= r.debt;
        r.debt = 0;
      }
    }
  }
  function discussion(s, p) {
    const m = s.market,
      e = m.seen[p.id],
      problems = issues(p),
      author = handles[(s.day + p.id + (e.threads || 0)) % 8];
    const other = m.rivals[(s.day + p.id) % 8].chip;
    const variants = [
      [
        'Поддержка',
        problems.length
          ? 'На стенде с ' +
            p.name +
            ' повторяется проблема: ' +
            problems[Math.floor((e.threads || 0) / 7) % problems.length] +
            ' Есть исправление?'
          : 'Прогнал тесты ' + p.name + ' под нагрузкой. Сбоев за смену не увидел.',
      ],
      [
        'Рынок',
        'Сравниваю ' +
          p.name +
          ' (' +
          price(p.price) +
          ') и ' +
          other.name +
          ' (' +
          price(other.price) +
          '). Для небольшой партии разница ощутима.',
      ],
      [
        'Проекты',
        'Собрал контроллер освещения на ' + p.name + '. Задействовал GPIO, исходники схемы выложил.',
      ],
      [
        'Поддержка',
        p.docs < 3
          ? 'Для ' + p.name + ' нужен пример запуска с нуля. Пока приходится разбирать регистры вручную.'
          : 'У ' + p.name + ' понятные примеры запуска. Рекомендую учебной группе.',
      ],
      [
        'Библиотеки',
        'Опубликовал библиотеку кольцевого буфера для ' +
          p.name +
          '. В комплекте есть минимальный пример.',
      ],
      [
        'Поддержка',
        !p.spec.can
          ? 'Добавите CAN в следующую ревизию ' + p.name + '? Хотим подключить датчики по общей шине.'
          : 'Нужна схема подключения CAN на ' + p.name + '. Можете добавить её в руководство?',
      ],
      [
        'Рынок',
        p.stock
          ? 'Взял ' + p.name + ' для прототипа. В наличии ещё ' + p.stock + ' шт.'
          : 'Не могу заказать ' + p.name + ': остатки разобрали. Когда следующая партия?',
      ],
    ];
    const [channel, message] = variants[(e.threads || 0) % variants.length];
    e.threads = (e.threads || 0) + 1;
    e.forum = cap(e.forum + (problems.length && channel === 'Поддержка' ? -0.025 : 0.012), -0.25, 0.3);
    post(s, channel, author, message, p.id);
  }
  function tick(s) {
    init(s);
    const m = s.market,
      products = active(s);
    m.demand = segments.map((_, i) => demand(s, i));
    m.rivals.forEach((r) => supply(s, r, products));
    const boost =
      (s.promo >= s.day ? 1.35 : 1) *
      (1 +
        s.staff.reduce(
          (n, x) => n + (x.role === 'Маркетолог' ? 0.07 + Math.min(0.1, x.xp * 0.001) : 0),
          0,
        ));
    const offers = m.rivals.map((r) => ({ p: r.chip, who: r.i + 1, rep: r.rep, community: 1, r }));
    products.forEach((p) => {
      const e = ecosystem(s, p);
      offers.push({
        p,
        who: 0,
        rep: s.rep,
        community:
          (1 + e.forum + (e.board ? 0.14 : 0)) * boost * (1 - 0.035 * Math.min(5, issues(p).length)),
      });
    });
    const totals = Array(9).fill(0),
      bySegment = [],
      lostByProduct = {};
    const start = s.day % 8;
    for (let offset = 0; offset < 8; offset++) {
      const i = (start + offset) % 8;
      const weights = offers.map((o) =>
        o.p.stock > 0
          ? appeal(o.p, o.rep, i, s.day, o.community) * cap(o.p.stock / (m.demand[i] * 0.4), 0.45, 1)
          : 0,
      );
      const clones = offers.map((o, j) =>
        o.who === 0 && m.seen[o.p.id].clone ? weights[j] * ([0, 6].includes(i) ? 0.34 : 0.11) : 0,
      );
      const mass = 0.45 + weights.reduce((a, b) => a + b, 0) + clones.reduce((a, b) => a + b, 0);
      const slice = Array(9).fill(0);
      offers.forEach((o, j) => {
        const units = Math.min(o.p.stock, Math.floor((m.demand[i] * weights[j]) / mass));
        o.p.stock -= units;
        o.p.sold += units;
        slice[o.who] += units;
        if (o.r) o.r.cash += units * o.p.price;
        if (clones[j]) {
          const r = m.rivals[6],
            count = Math.min(r.chip.stock, Math.floor((m.demand[i] * clones[j]) / mass));
          r.chip.stock -= count;
          r.chip.sold += count;
          r.cash += count * o.p.price * 0.62;
          slice[7] += count;
          lostByProduct[o.p.id] = (lostByProduct[o.p.id] || 0) + count;
        }
        o.revenue = (o.revenue || 0) + units * o.p.price;
      });
      bySegment[i] = slice;
      slice.forEach((v, j) => (totals[j] += v));
    }
    const rev = offers.filter((o) => o.who === 0).reduce((n, o) => n + o.revenue, 0);
    if (rev > 0) income(s, Math.round(rev * 100) / 100, 'Продажи MCU');
    m.shares = totals;
    m.bySegment = bySegment;
    const sum = totals.reduce((a, b) => a + b, 0);
    m.history.push({
      day: s.day,
      units: totals[0],
      share: totals[0] / Math.max(1, sum),
      prices: m.rivals.map((r) => r.chip.price),
      own: products.length ? products.reduce((a, p) => a + p.price, 0) / products.length : null,
    });
    if (m.history.length > 90) m.history.shift();
    m.listings.forEach((l) => {
      const p = products.find((p) => p.id === l.pid);
      if (p && l.type === 'Оригинал') l.value = p.price;
      if (l.type === 'Совместимый клон') l.orders += lostByProduct[l.pid] || 0;
      else if (l.type === 'Оригинал') {
        const o = offers.find((o) => (p ? o.p === p : o.p.name === l.name));
        if (o) {
          l.value = o.p.price;
          l.orders += Math.floor((o.revenue / o.p.price) * 0.11);
        }
      } else l.orders += Math.floor((2 + ((s.day + l.id) % 7)) * l.quality);
    });
    if (products.length && s.day % 4 === 0)
      discussion(s, products[Math.floor(s.day / 4) % products.length]);
  }
  function chart(history, read, label, format, color) {
    const values = history.map(read).filter(Number.isFinite);
    if (!values.length) return '<p class="muted">' + label + ' · ожидаются первые данные</p>';
    const min = Math.min(...values),
      max = Math.max(...values),
      span = max - min;
    const points = values.map(
      (v, i) =>
        (4 + (292 * i) / Math.max(1, values.length - 1)).toFixed(1) +
        ',' +
        (span ? 64 - (58 * (v - min)) / span : 35).toFixed(1),
    );
    return (
      '<figure style="margin:12px 0"><figcaption>' +
      label +
      ' <strong>' +
      format(values.at(-1)) +
      '</strong></figcaption><svg role="img" aria-label="' +
      label +
      '" viewBox="0 0 300 70" preserveAspectRatio="none" style="display:block;width:100%;height:70px"><path d="M0 66H300" fill="none" stroke="currentColor" opacity=".18"/><polyline points="' +
      points.join(' ') +
      '" fill="none" stroke="' +
      color +
      '" stroke-width="2.5" vector-effect="non-scaling-stroke"/><circle cx="' +
      points.at(-1).split(',')[0] +
      '" cy="' +
      points.at(-1).split(',')[1] +
      '" r="3" fill="' +
      color +
      '"/></svg><small class="muted">Диапазон ' +
      format(min) +
      ' – ' +
      format(max) +
      ' · ' +
      values.length +
      ' дн.</small></figure>'
    );
  }
  function marketView(s) {
    const m = s.market,
      i = m.segment,
      [title, , budget, , , , focus] = segments[i],
      slice = m.bySegment?.[i] || m.shares.map(() => 0),
      sum = slice.reduce((a, b) => a + b, 0);
    const chips = [
      ...active(s).map((p) => ({ p, company: s.name })),
      ...m.rivals.map((r) => ({ p: r.chip, company: makers[r.i][0] })),
    ];
    const sorted = [
      { name: s.name, count: slice[0] },
      ...m.rivals.map((r) => ({ name: makers[r.i][0], count: slice[r.i + 1] })),
    ].sort((a, b) => b.count - a.count);
    return (
      '<section class="panel"><h2>Рынок микроконтроллеров</h2><div class="row">' +
      segments.map((x, k) => btn(x[0], 'm-segment', k, k === i ? 'primary' : '')).join('') +
      '</div><h3>' +
      title +
      '</h3><p>' +
      focus +
      ' · бюджет ' +
      price(budget) +
      '/шт. · спрос ' +
      m.demand[i] +
      ' шт./день</p><div class="list">' +
      sorted
        .filter((x) => x.count || x.name === s.name)
        .map(
          (x) =>
            '<div><span>' +
            esc(x.name) +
            ' · ' +
            x.count +
            ' шт. (' +
            pct(x.count / Math.max(1, sum)) +
            ')</span><div style="background:#83939733;height:5px"><div style="background:#34aba8;height:100%;width:' +
            pct(x.count / Math.max(1, sum)) +
            '"></div></div></div>',
        )
        .join('') +
      '</div></section>' +
      '<div class="grid"><section class="panel"><h3>Продажи компании</h3>' +
      chart(m.history, (h) => h.units, 'За день, шт.', String, '#ed9365') +
      chart(m.history, (h) => h.share, 'Доля всего рынка', pct, '#35bcb0') +
      '</section><section class="panel"><h3>Цены предложения</h3>' +
      chart(m.history, (h) => h.prices[i], makers[i][0], price, '#a5a0e6') +
      chart(m.history, (h) => h.own, 'Ваши MCU в среднем', price, '#ed9365') +
      '</section></div>' +
      '<section class="panel"><h3>Сравнение продукции</h3><div style="overflow-x:auto"><table><thead><tr><th>MCU / производитель</th><th>Цена</th><th>Произв.</th><th>мВт</th><th>Надёжн.</th><th>Возраст</th></tr></thead><tbody>' +
      chips
        .map(
          ({ p, company }) =>
            '<tr><td>' +
            esc(p.name) +
            '<br><small>' +
            esc(company) +
            '</small></td><td>' +
            price(p.price) +
            '</td><td>' +
            Math.round(p.stats.perf) +
            '</td><td>' +
            p.stats.power.toFixed(1) +
            '</td><td>' +
            Math.round(p.stats.reliability) +
            '%</td><td>' +
            Math.max(0, s.day - p.release) +
            ' дн.</td></tr>',
        )
        .join('') +
      '</tbody></table></div></section>' +
      '<section class="panel"><h3>Конкуренты</h3><div class="list">' +
      m.rivals
        .map(
          (r) =>
            '<div><strong>' +
            makers[r.i][0] +
            '</strong> · ' +
            makers[r.i][2] +
            '<br><small>Поколение ' +
            (r.gen + 1) +
            ' · исследования ' +
            Math.min(99, Math.floor((r.research / (105 + r.i * 4 + r.gen * 28)) * 100)) +
            '% · ' +
            (r.cash < 6000 ? 'Нехватка средств' : 'Капитал ' + money(r.cash)) +
            '</small></div>',
        )
        .join('') +
      '</div></section>'
    );
  }
  function forumView(s) {
    const m = s.market;
    return (
      '<section class="panel"><h2>Форум разработчиков</h2><div class="row">' +
      channels.map((c) => btn(c, 'm-channel', c, m.channel === c ? 'primary' : '')).join('') +
      '</div></section>' +
      active(s)
        .map(
          (p) =>
            '<section class="panel"><strong>' +
            esc(p.name) +
            '</strong><div class="row">' +
            (m.seen[p.id]?.announce
              ? 'Анонс опубликован'
              : btn('Объявить о выпуске', 'm-announce', p.id)) +
            (p.docs < 5
              ? btn('Дополнить документацию · ' + money(240 * (p.docs + 1)), 'm-docs', p.id)
              : 'Документация готова') +
            btn('Лаборатория', 'go', 'lab') +
            '</div></section>',
        )
        .join('') +
      '<div class="list">' +
      (m.posts
        .filter((a) => m.channel === 'Все' || a.channel === m.channel)
        .map(
          (a) =>
            '<article class="panel"><small class="muted">' +
            esc(a.channel) +
            ' · день ' +
            a.day +
            '</small><h3>' +
            esc(a.author) +
            '</h3><p>' +
            esc(a.message) +
            '</p>' +
            (a.answer
              ? '<p><strong>' + esc(s.name) + '</strong> · ' + esc(a.answer) + '</p>'
              : a.author === s.name
                ? ''
                : btn(
                    a.channel === 'Поддержка' ? 'Ответить в поддержку' : 'Ответить сообществу',
                    'm-reply',
                    a.id,
                  )) +
            '</article>',
        )
        .join('') || '<p class="panel muted">Пока нет обсуждений в этом разделе.</p>') +
      '</div>'
    );
  }
  function shopView(s) {
    const m = s.market,
      filters = ['Все', ...new Set(m.listings.map((l) => l.type))];
    return (
      '<section class="panel"><h2>JadePort · электронные компоненты</h2><div class="row">' +
      filters.map((f) => btn(f, 'm-filter', f, m.shopFilter === f ? 'primary' : '')).join('') +
      '</div></section><div class="grid">' +
      m.listings
        .filter((l) => m.shopFilter === 'Все' || l.type === m.shopFilter)
        .map(
          (l) =>
            '<article class="panel"><small class="muted">' +
            esc(l.type) +
            '</small><h3>' +
            esc(l.name) +
            '</h3><div class="row"><strong>' +
            price(l.value) +
            '</strong><span>Доставка ' +
            price(l.delivery) +
            '</span></div><p>' +
            esc(l.seller) +
            ' · ★ ' +
            (3 + l.quality * 2).toFixed(1) +
            ' · заказов ' +
            l.orders +
            '</p><p>«' +
            l.review +
            '»</p>' +
            (l.samples
              ? '<small class="good">Образец проверен · качество ' +
                Math.round(l.quality * 100) +
                '%</small>'
              : btn('Исследовать образец · ' + price(l.value + l.delivery), 'm-sample', l.id)) +
            '</article>',
        )
        .join('') +
      '</div>'
    );
  }
  function view(s, page) {
    init(s);
    return page === 'market' ? marketView(s) : page === 'forum' ? forumView(s) : shopView(s);
  }
  function action(s, key, arg) {
    init(s);
    const m = s.market,
      id = Number(arg);
    if (key === 'm-segment' && segments[id]) m.segment = id;
    if (key === 'm-channel' && channels.includes(arg)) m.channel = arg;
    if (key === 'm-filter' && (arg === 'Все' || m.listings.some((l) => l.type === arg)))
      m.shopFilter = arg;
    if (key === 'm-sample') {
      const l = m.listings.find((a) => a.id === id);
      if (
        l &&
        !l.samples &&
        spend(s, Math.round((l.value + l.delivery) * 100) / 100, 'Образец с JadePort')
      ) {
        l.samples++;
        l.orders++;
        s.rp++;
        notify('Лаборатория измерила параметры образца. +1 ОИ');
      }
    }
    if (key === 'm-reply') {
      const a = m.posts.find((a) => a.id === id);
      if (a && !a.answer && a.author !== s.name) {
        a.answer =
          a.channel === 'Поддержка'
            ? 'Спасибо за отчёт. Передали инженерам для проверки.'
            : 'Спасибо за обратную связь! Команда читает эту тему.';
        if (m.seen[a.product])
          m.seen[a.product].forum = cap(m.seen[a.product].forum + 0.025, -0.25, 0.3);
        s.rep = Math.min(100, s.rep + 0.15);
        notify('Ответ опубликован');
      }
    }
    if (key === 'm-announce' || key === 'm-docs') {
      const p = active(s).find((p) => p.id === id);
      if (!p) return;
      const e = ecosystem(s, p);
      if (key === 'm-announce' && !e.announce) {
        e.announce = true;
        e.forum = Math.min(0.3, e.forum + 0.07);
        m.channel = 'Все';
        post(
          s,
          'Рынок',
          s.name,
          'Представляем ' + p.name + ' серии ' + p.series + '. Цена чипа — ' + price(p.price) + '.',
          p.id,
        );
      }
      if (key === 'm-docs' && p.docs < 5 && spend(s, 240 * (p.docs + 1), 'Документация ' + p.name)) {
        p.docs++;
        m.channel = 'Все';
        post(
          s,
          'Поддержка',
          s.name,
          'Вышла версия ' +
            p.docs +
            ' документации ' +
            p.name +
            ' с примерами настройки и описанием выводов.',
          p.id,
        );
      }
    }
  }
  return { init, tick, view, action };
})();

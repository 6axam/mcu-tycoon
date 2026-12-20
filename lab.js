const Lab = (() => {
  const parts = [
    ['reg', 'Стабилизатор', ['80 мА', '250 мА', '600 мА']],
    ['cap', 'Конденсатор', ['1 мкФ', '10 мкФ', '47 мкФ']],
    ['ant', 'Антенна', ['Нет', 'Печатная', 'Внешняя']],
    ['usb', 'USB-разъём', ['Нет', 'Mini-B', 'Micro-B']],
    ['prog', 'Программатор', ['Нет', 'ISP', 'Отладчик']],
  ];
  const templates = {
    gpio: [
      'Мигание LED',
      'void main(void) {\n  gpio_mode(0, OUTPUT);\n  while (1) {\n    gpio_toggle(0);\n    delay_ms(250);\n  }\n}',
    ],
    adc: [
      'Чтение ADC',
      'void main(void) {\n  adc_init();\n  while (1) {\n    adc_read(0);\n    delay_ms(10);\n  }\n}',
    ],
    radio: [
      'Передача Wi-Fi',
      'void main(void) {\n  wifi_init();\n  while (1) {\n    wifi_send(42);\n    delay_ms(100);\n  }\n}',
    ],
  };
  const maxLevel = (key) => (key === 'docs' ? 5 : 3);
  const tasks = {
    board: 'Плата',
    sdk: 'SDK',
    drivers: 'Драйверы',
    libs: 'Библиотеки',
    docs: 'Документация',
  };
  const benches = {
    power: 'Питание',
    bus: 'Шины и DMA',
    signal: 'Помехи PCB',
    silicon: 'Проверка кристалла',
    software: 'Пример SDK',
  };
  const initial = () => ({
    reg: 0,
    cap: 0,
    ant: 0,
    usb: 1,
    prog: 1,
    route: 0,
    pos: { reg: 0, cap: 1, ant: 3, usb: 4, prog: 7 },
  });
  const copy = (o) => JSON.parse(JSON.stringify(o));
  const selected = (s) => s.products?.find((p) => p.id === s.labProduct) || s.products?.[0];
  function prepare(p) {
    p.lab ||= {
      tab: 'board',
      part: 'reg',
      code: templates.gpio[1],
      logs: [],
      draft: copy(p.board || initial()),
    };
    return p.lab;
  }
  const dist = (a, b) => Math.abs((a % 4) - (b % 4)) + Math.abs((a >> 2) - (b >> 2));
  const radio = (p) => !!(p.spec.wifi || p.spec.bt || p.spec.zigbee);
  const draw = (p) => Math.round(20 + p.stats.power / 3.3 + (p.spec.wifi ? 205 : radio(p) ? 35 : 10));
  const capacity = (b) => [80, 250, 600][b.reg] + [3, 18, 64][b.cap];
  const noise = (b) =>
    (b.route === 0 ? 3 : b.route === 1 ? 1 : 0) +
    (dist(b.pos.cap, 5) > 1 ? 2 : 0) +
    (b.ant && dist(b.pos.ant, b.pos.reg) <= 1 ? 1 : 0);
  function diagnose(p) {
    const b = p.board,
      spec = p.spec,
      findings = [];
    if (b && capacity(b) < draw(p)) findings.push(['power', 'Под нагрузкой плата перезагружается.']);
    if (b && radio(p) && !b.ant)
      findings.push(['signal', 'Радиомодуль теряет связь уже на короткой дистанции.']);
    if (b && noise(b) >= 3) findings.push(['signal', 'На фронтах сигнала видны помехи.']);
    if (
      Number(spec.adc > 0) + Number(spec.usb > 0) + Number(spec.can > 0) + Number(radio(p)) >
      Number(spec.dma || 0) + 1
    )
      findings.push(['bus', 'При одновременном опросе периферии теряются отсчёты.']);
    if (Number(spec.testing) < 1 || p.stats.reliability < 70)
      findings.push(['silicon', 'В серии встречаются нестабильные экземпляры.']);
    if (b && !b.usb && !b.prog)
      findings.push(['software', 'На плате нет разъёма для загрузки прошивки.']);
    if ((spec.usb || spec.can) && !(p.drivers > 0))
      findings.push(['software', 'Для цифрового интерфейса не хватает драйвера.']);
    if (radio(p) && !(p.libs > 0))
      findings.push(['software', 'Для радиомодуля не хватает библиотеки обмена.']);
    if ((p.docs || 0) < 1) findings.push(['docs', 'В руководстве не хватает примера первого запуска.']);
    if ((p.sdk || 0) < 1) findings.push(['software', 'Пример из комплекта SDK зависает при старте.']);
    return findings;
  }
  const issues = (p) => diagnose(p).map((x) => x[1]);
  function check(p, source) {
    const lines = source
      .replace(/\/\/[^\n]*/g, '')
      .trim()
      .split(/\n/);
    if (!/^void\s+main\s*\(\s*(void)?\s*\)\s*\{/.test(lines[0]))
      return 'Строка 1 · ожидается void main(void) {';
    let depth = 0,
      didWork = false,
      gpioPins = new Set(),
      adc = false,
      wifi = false,
      loop = false,
      delays = false;
    for (let i = 0; i < lines.length; i++) {
      const line = lines[i].trim(),
        fail = (reason) => 'Строка ' + (i + 1) + ' · ' + reason;
      if (!line) continue;
      if (i === 0) {
        depth++;
        continue;
      }
      if (!depth) return fail('команда вне main');
      if (line === '}') {
        depth--;
        continue;
      }
      if (/^while\s*\(\s*1\s*\)\s*\{$/.test(line)) {
        depth++;
        loop = true;
        continue;
      }
      const m = line.match(/^(\w+)\s*\(([^()]*)\)\s*;$/);
      if (!m) return fail('ожидается вызов функции с точкой с запятой');
      const fn = m[1],
        args = m[2].trim(),
        n = Number(args),
        pin = args.match(/^(\d+)\s*,\s*OUTPUT$/);
      if (fn === 'gpio_mode') {
        if (!pin || +pin[1] >= p.spec.gpio) return fail('недоступный вывод или режим GPIO');
        gpioPins.add(+pin[1]);
      } else if (fn === 'gpio_toggle') {
        if (!/^\d+$/.test(args) || !gpioPins.has(n))
          return fail('сначала настройте вывод через gpio_mode');
        didWork = true;
      } else if (fn === 'adc_init' || fn === 'wifi_init') {
        if (args) return fail('инициализация вызывается без аргументов');
        if (fn === 'adc_init') {
          if (!p.spec.adc) return fail('ADC отсутствует у этого MCU');
          adc = true;
        } else {
          if (!p.spec.wifi) return fail('Wi-Fi отсутствует у этого MCU');
          wifi = true;
        }
      } else if (fn === 'adc_read') {
        if (!adc || !/^\d+$/.test(args) || n >= p.spec.adc)
          return fail('проверьте канал и вызов adc_init');
        didWork = true;
      } else if (fn === 'wifi_send') {
        if (!wifi || !/^\d+$/.test(args) || n > 255) return fail('нужны wifi_init и байт 0…255');
        didWork = true;
      } else if (fn === 'delay_ms') {
        if (!/^\d+$/.test(args) || n < 1 || n > 60000) return fail('интервал должен быть 1…60000 мс');
        if (depth > 1) delays = true;
      } else return fail('неизвестная функция ' + fn);
    }
    if (depth) return 'Не закрыта фигурная скобка';
    if (!didWork) return 'Добавьте операцию с периферией';
    if (loop && !delays) return 'В цикле нужен delay_ms для обслуживания периферии';
    return '';
  }
  function pcb(p, b, part) {
    const points = (i) => [58 + 68 * (i % 4), 44 + 57 * (i >> 2)];
    const color = '#e8c277';
    const tracks = parts
      .filter(([key]) => !['ant', 'usb', 'prog'].includes(key) || b[key])
      .map(([key], i) => {
        const [x, y] = points(b.pos[key]),
          dx = 124 + (i - 2) * 4,
          dy = 101 + (i - 2) * 3;
        return (
          '<path d="M' +
          x +
          ' ' +
          y +
          (b.route === 0
            ? ' L' + dx + ' ' + dy
            : b.route === 1
              ? ' H' + dx + ' V' + dy
              : ' V' + (dy - 14) + ' L' + (x + 14) + ' ' + dy + ' H' + dx) +
          '" />'
        );
      })
      .join('');
    const shapes = {
      reg: '<rect x="-13" y="-9" width="26" height="18" rx="2" fill="#263d4a"/><path d="M-8 10v5m8-5v5m8-5v5M-8-10v-4h16v4" stroke="#b6c6be" stroke-width="3"/>',
      cap: '<rect x="-9" y="-6" width="18" height="12" rx="2" fill="#c4a071" stroke="#e9cf98"/><path d="M-9-5v10m18-10v10" stroke="#d7dcda" stroke-width="4"/>',
      ant: '<path d="M-18 8v-16h7V4h6V-8h6V4h6V-8h8" fill="none" stroke="#e8c277" stroke-width="3"/>',
      usb: '<rect x="-16" y="-10" width="32" height="20" rx="4" fill="#a5bbc4"/><rect x="-12" y="-4" width="24" height="8" rx="2" fill="#203540"/>',
      prog:
        '<rect x="-16" y="-9" width="32" height="18" rx="2" fill="#172e33"/>' +
        [-9, 0, 9]
          .map((x) =>
            [-4, 4]
              .map(
                (y) =>
                  '<rect x="' +
                  (x - 1) +
                  '" y="' +
                  (y - 1) +
                  '" width="3" height="3" fill="' +
                  color +
                  '"/>',
              )
              .join(''),
          )
          .join(''),
    };
    const cells = Array.from({ length: 12 }, (_, i) => {
      const [x, y] = points(i),
        key = parts.find(([k]) => b.pos[k] === i)?.[0];
      if (i === 5)
        return (
          '<g transform="translate(' +
          x +
          ' ' +
          y +
          ')"><rect x="-21" y="-19" width="42" height="38" rx="4" fill="#162127" stroke="#b3bcac" stroke-width="3" stroke-dasharray="2 3"/><text text-anchor="middle" y="4" fill="white" font-size="10">MCU</text></g>'
        );
      const label = key ? parts.find((a) => a[0] === key)[1] : 'Пустая позиция';
      return (
        '<g role="button" aria-label="' +
        label +
        ', позиция ' +
        (i + 1) +
        '" data-action="l-place" data-arg="' +
        i +
        '" cursor="pointer" transform="translate(' +
        x +
        ' ' +
        y +
        ')"><title>' +
        label +
        '</title><rect x="-29" y="-24" width="58" height="49" rx="6" fill="' +
        (key === part ? '#3a8079' : 'transparent') +
        '" stroke="' +
        (key === part ? '#84e3cb' : '#85cbbd44') +
        '" stroke-dasharray="' +
        (key === part ? '0' : '2 6') +
        '"/>' +
        (key
          ? '<g opacity="' +
            (['ant', 'usb', 'prog'].includes(key) && !b[key] ? '.27' : '1') +
            '">' +
            shapes[key] +
            '</g><text y="21" text-anchor="middle" fill="#ddebcd" font-size="7">' +
            { reg: 'U1 · LDO', cap: 'C1', ant: 'ANT', usb: 'J1 · USB', prog: 'J2 · DBG' }[key] +
            '</text>'
          : '') +
        '</g>'
      );
    }).join('');
    return (
      '<svg viewBox="0 0 320 206" class="lab-pcb" aria-label="Монтажная плата"><rect x="4" y="4" width="312" height="198" rx="14" fill="#185a52" stroke="#699c82" stroke-width="2"/>' +
      [
        [16, 16],
        [304, 16],
        [16, 190],
        [304, 190],
      ]
        .map(
          ([x, y]) =>
            '<circle cx="' +
            x +
            '" cy="' +
            y +
            '" r="5" fill="#132c35" stroke="#d6b881" stroke-width="2"/>',
        )
        .join('') +
      '<g opacity=".72" fill="none" stroke="' +
      color +
      '" stroke-linecap="round" stroke-width="2">' +
      tracks +
      '</g>' +
      cells +
      '<text x="37" y="192" fill="#cde2c2" font-size="8" letter-spacing="2">EVK / REV ' +
      ((p.board?.rev || 0) + 1) +
      '</text></svg>'
    );
  }
  function quote(s, p, type) {
    const b = p.lab.draft,
      level = Number(p[type] || 0);
    if (type === 'board')
      return [
        1100 + b.reg * 240 + b.cap * 70 + b.ant * 120 + b.usb * 55 + b.prog * 135 + b.route * 280,
        Math.max(2, 6 + b.route - Math.floor((s.equipment || 0) / 2)),
      ];
    return [
      { sdk: 700, drivers: 520, libs: 400, docs: 260 }[type] * (1 + level),
      Math.max(
        1,
        Math.ceil(
          (3 + level * 2) / (1 + 0.12 * skill(s, 'Программист') + 0.14 * Design.effect(s, 'software')),
        ),
      ),
    ];
  }
  function start(s, p, type) {
    const l = p.lab;
    if (l.job) return notify('Лаборатория уже работает над этим продуктом');
    if (type !== 'board' && (p[type] || 0) >= maxLevel(type))
      return notify('Достигнут максимальный уровень');
    if (
      type === 'board' &&
      p.board &&
      parts.every(([k]) => p.board[k] === l.draft[k] && p.board.pos[k] === l.draft.pos[k]) &&
      p.board.route === l.draft.route
    )
      return notify('Внесите изменения в следующую ревизию');
    if (type === 'sdk') {
      const error = check(p, l.code);
      if (error) {
        l.result = error;
        return notify(error);
      }
    }
    const [cost, days] = quote(s, p, type);
    if (!spend(s, cost, tasks[type] + ' · ' + p.name)) return;
    l.job = {
      type,
      end: s.day + days,
      board: type === 'board' ? copy(l.draft) : null,
      code: type === 'sdk' ? l.code : null,
    };
    notify(tasks[type] + ' в работе · ' + days + ' дн.');
  }
  function tick(s) {
    for (const p of s.products || []) {
      const l = p.lab,
        j = l?.job;
      if (!j || s.day < j.end) continue;
      if (j.type === 'board') {
        p.board = { ...j.board, rev: (p.board?.rev || 0) + 1 };
      } else {
        p[j.type] = Math.min(maxLevel(j.type), (p[j.type] || 0) + 1);
        if (j.type === 'sdk') l.published = j.code;
      }
      l.job = null;
      notify(p.name + ' · ' + tasks[j.type] + ' · работа завершена');
    }
  }
  function test(s, p, key) {
    const l = p.lab;
    if (['signal', 'power'].includes(key) && !p.board)
      return notify('Для измерения нужна выпущенная плата');
    const faults = diagnose(p).filter(([k]) => k === key);
    const b = p.board;
    const samples = {
      power: () => draw(p) + ' мА пик / ' + capacity(b) + ' мА запас источника',
      bus: () => p.spec.dma + ' кан. DMA · параллельный обмен',
      signal: () => 'Индекс помех ' + noise(b) + ' / порог 3',
      silicon: () =>
        'Надёжность ' + Math.round(p.stats.reliability) + '% · контроль ' + p.spec.testing + '/3',
      software: () => 'SDK ' + (p.sdk || 0) + '.0 · запуск примера',
    };
    const detail = skill(s, 'Тестировщик') > 0 || (s.equipment || 0) > 0;
    const hints = {
      power: 'Сравните номинал стабилизатора с пиковым током и проверьте ёмкость C1.',
      bus: 'Следующая ревизия MCU может получить дополнительные каналы DMA.',
      signal: 'Проверьте антенну, длину возвратного пути и расстояние от C1 до MCU.',
      silicon: 'Повторите квалификацию на следующей ревизии MCU.',
      software: 'Проверьте пример в редакторе и выпустите SDK.',
    };
    l.logs.unshift({
      day: s.day,
      key,
      good: !faults.length,
      text:
        samples[key]() +
        ' · ' +
        (faults.length ? faults.map((x) => x[1]).join(' ') : 'Тест пройден.') +
        (detail && faults.length ? ' ' + hints[key] : ''),
    });
    l.logs.length = Math.min(l.logs.length, 12);
  }
  function input(s, target) {
    if (target?.id === 'lab-code') {
      const p = selected(s);
      if (p) {
        const l = prepare(p);
        l.code = target.value.slice(0, 4000);
        l.result = '';
      }
    }
  }
  function action(s, a, arg) {
    if (!a.startsWith('l-')) return false;
    if (a === 'l-product') {
      if (s.products.some((p) => p.id === Number(arg))) s.labProduct = Number(arg);
      return true;
    }
    const p = selected(s);
    if (!p) return true;
    const l = prepare(p),
      b = l.draft;
    if (a === 'l-tab' && ['board', 'sdk', 'bench'].includes(arg)) l.tab = arg;
    if (a === 'l-part' && parts.some(([k]) => k === arg)) l.part = arg;
    if (a === 'l-place') {
      const i = Number(arg);
      if (Number.isInteger(i) && i >= 0 && i < 12 && i !== 5) {
        const other = parts.find(([k]) => b.pos[k] === i);
        if (other) b.pos[other[0]] = b.pos[l.part];
        b.pos[l.part] = i;
      }
    }
    if (a === 'l-tier' && ['0', '1', '2'].includes(String(arg))) b[l.part] = Number(arg);
    if (a === 'l-route' && ['0', '1', '2'].includes(String(arg))) b.route = Number(arg);
    if (a === 'l-template' && Object.hasOwn(templates, arg)) {
      l.code = templates[arg][1];
      l.result = '';
    }
    if (a === 'l-check') {
      const error = check(p, l.code);
      l.result = error || 'Проверка пройдена. Пример готов к выпуску.';
    }
    if (a === 'l-start' && Object.hasOwn(tasks, arg)) start(s, p, arg);
    if (a === 'l-test' && Object.hasOwn(benches, arg)) test(s, p, arg);
    return true;
  }
  function startBtn(s, p, type) {
    const [cost, days] = quote(s, p, type),
      label = type === 'board' ? 'Выпустить ревизию' : tasks[type] + ' ' + ((p[type] || 0) + 1) + '.0';
    if (type !== 'board' && (p[type] || 0) >= maxLevel(type))
      return '<span class="good">' + tasks[type] + ' ' + maxLevel(type) + '.0</span>';
    if (p.lab.job) return '';
    return btn(
      label + ' · ' + money(cost) + ' / ' + days + ' дн.',
      'l-start',
      type,
      type === 'board' || type === 'sdk' ? 'primary' : '',
    );
  }
  function view(s) {
    const p = selected(s);
    if (!p)
      return (
        '<div class="panel"><h2>Лаборатория</h2><p>Выпустите первый микроконтроллер, чтобы спроектировать отладочную плату и проверить её на стенде.</p>' +
        btn('Разработать MCU', 'go', 'design', 'primary') +
        '</div>'
      );
    const l = prepare(p),
      b = l.draft,
      current = parts.find(([k]) => k === l.part);
    const options = (arr, action, value) =>
      arr.map(([k, v]) => btn(v, action, k, k === value ? 'primary' : '')).join('');
    let body = '';
    if (l.tab === 'board')
      body =
        '<div class="lab-columns"><section>' +
        pcb(p, b, l.part) +
        '<p class="muted">Выберите компонент, затем коснитесь его нового места на плате.</p></section><section><div class="row">' +
        options(parts, 'l-part', l.part) +
        '</div><h3>' +
        current[1] +
        '</h3><div class="row">' +
        options(
          current[2].map((v, i) => [i, v]),
          'l-tier',
          b[l.part],
        ) +
        '</div><h3>Разводка PCB</h3><div class="row">' +
        options(
          ['Прямая', 'Разнесённые шины', 'Полигон земли'].map((v, i) => [i, v]),
          'l-route',
          b.route,
        ) +
        '</div><p class="muted">Выпущено ревизий · ' +
        (p.board?.rev || 0) +
        '</p>' +
        startBtn(s, p, 'board') +
        '</section></div>';
    if (l.tab === 'sdk')
      body =
        '<div class="lab-columns"><section><h3>Редактор псевдо-C</h3><div class="row">' +
        Object.entries(templates)
          .map(([k, v]) => btn(v[0], 'l-template', k))
          .join('') +
        '</div><textarea id="lab-code" aria-label="Исходный код примера SDK" spellcheck="false" maxlength="4000">' +
        esc(l.code) +
        '</textarea><div class="row">' +
        btn('Проверить код', 'l-check') +
        startBtn(s, p, 'sdk') +
        '</div>' +
        (l.result ? '<p aria-live="polite">' + esc(l.result) + '</p>' : '') +
        '</section><section><h3>Комплект разработчика</h3><div class="list">' +
        ['sdk', 'drivers', 'libs', 'docs']
          .map(
            (k) =>
              '<div class="lab-line"><strong>' +
              tasks[k] +
              '</strong><span>ур. ' +
              (p[k] || 0) +
              '/' +
              maxLevel(k) +
              '</span></div>' +
              (k === 'sdk' ? '' : startBtn(s, p, k)),
          )
          .join('') +
        '</div></section></div>';
    if (l.tab === 'bench')
      body =
        '<section><h3>Стендовые испытания</h3><div class="row">' +
        Object.entries(benches)
          .map(([k, v]) => btn(v, 'l-test', k))
          .join('') +
        '</div><h3>Журнал измерений</h3>' +
        (l.logs.length
          ? l.logs
              .map(
                (x) =>
                  '<div class="lab-log"><b class="' +
                  (x.good ? 'good' : 'bad') +
                  '">' +
                  (x.good ? 'PASS' : 'FAIL') +
                  '</b> <small>День ' +
                  x.day +
                  ' / ' +
                  benches[x.key] +
                  '</small><br>' +
                  esc(x.text) +
                  '</div>',
              )
              .join('')
          : '<p class="muted">Подключите нужный стенд, чтобы получить первое измерение.</p>') +
        btn('Новая ревизия MCU', 'revise', p.id) +
        '</section>';
    return (
      '<style>.lab-columns{display:grid;grid-template-columns:minmax(220px,1fr) minmax(240px,1fr);gap:18px;align-items:start}.lab-pcb{display:block;width:100%;max-width:490px;margin:auto;filter:drop-shadow(0 7px 7px #08172966)}.lab-line{display:flex;justify-content:space-between;gap:10px;border-bottom:1px solid #53737c60;padding:5px 0}.lab-log{padding:9px 0;border-top:1px solid #48677270}.lab-area textarea{display:block;box-sizing:border-box;width:100%;margin:9px 0;min-height:170px;border:1px solid #437581;border-radius:7px;resize:vertical;padding:10px;background:#0b1d2a;color:#a2e7d8;font:13px/1.5 monospace}.lab-area h3{margin:12px 0 8px}@media(max-width:580px){.lab-columns{grid-template-columns:1fr}}</style><div class="lab-area"><div class="row">' +
      s.products
        .map((item) => btn(item.name, 'l-product', item.id, item === p ? 'primary' : ''))
        .join('') +
      '</div><h2>' +
      esc(p.name) +
      ' · Лаборатория</h2><div class="row">' +
      options(
        [
          ['board', 'Монтаж платы'],
          ['sdk', 'SDK и код'],
          ['bench', 'Диагностика'],
        ],
        'l-tab',
        l.tab,
      ) +
      '</div>' +
      (l.job
        ? '<p class="good">' +
          tasks[l.job.type] +
          ' в работе · ещё ' +
          Math.max(0, l.job.end - s.day) +
          ' дн.</p>'
        : '') +
      '<div class="panel" style="margin-top:12px">' +
      body +
      '</div></div>'
    );
  }
  return { view, action, input, tick, issues };
})();

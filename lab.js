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
  const draw = (p) =>
    Math.round(20 + p.stats.power / 3.3 + (p.spec.wifi ? 205 : radio(p) ? 35 : 10));
  const capacity = (b) => [80, 250, 600][b.reg] + [3, 18, 64][b.cap];
  const noise = (b) =>
    (b.route === 0 ? 3 : b.route === 1 ? 1 : 0) +
    (dist(b.pos.cap, 5) > 1 ? 2 : 0) +
    (b.ant && dist(b.pos.ant, b.pos.reg) <= 1 ? 1 : 0);
  function diagnose(p) {
    const b = p.board,
      spec = p.spec,
      findings = [];
    if (b && capacity(b) < draw(p))
      findings.push(['power', 'Под нагрузкой плата перезагружается.']);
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
    if ((p.docs || 0) < 1)
      findings.push(['docs', 'В руководстве не хватает примера первого запуска.']);
    if ((p.sdk || 0) < 1)
      findings.push(['software', 'Пример из комплекта SDK зависает при старте.']);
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
        if (!/^\d+$/.test(args) || n < 1 || n > 60000)
          return fail('интервал должен быть 1…60000 мс');
        if (depth > 1) delays = true;
      } else return fail('неизвестная функция ' + fn);
    }
    if (depth) return 'Не закрыта фигурная скобка';
    if (!didWork) return 'Добавьте операцию с периферией';
    if (loop && !delays) return 'В цикле нужен delay_ms для обслуживания периферии';
    return '';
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
          (3 + level * 2) /
            (1 + 0.12 * skill(s, 'Программист') + 0.14 * Design.effect(s, 'software')),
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
    if (a === 'l-code') {
      l.code = String(arg).slice(0, 4000);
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
  function showRelease(s, p, type) {
    if (p.lab.job || (type !== 'board' && (p[type] || 0) >= maxLevel(type))) return;
    const [cost, days] = quote(s, p, type);
    const label =
      type === 'board' ? 'Выпустить ревизию' : tasks[type] + ' ' + ((p[type] || 0) + 1) + '.0';
    row(b(label + ' · ' + money(cost) + ' / ' + days + ' дн.', 'l-start', type));
  }

  function boardView(s, p, l) {
    const draft = l.draft;
    const current = parts.find(([key]) => key === l.part);
    title('Монтажная плата · ревизия ' + ((p.board?.rev || 0) + 1));
    note(
      'Выберите компонент, затем его новое место на плате. Если место занято, компоненты поменяются местами.',
    );
    row(...parts.slice(0, 3).map(([key, label]) => b(label, 'l-part', key, key === l.part)));
    row(...parts.slice(3).map(([key, label]) => b(label, 'l-part', key, key === l.part)));
    for (let y = 0; y < 3; y++) {
      const cells = [];
      for (let x = 0; x < 4; x++) {
        const index = y * 4 + x;
        const part = parts.find(([key]) => draft.pos[key] === index);
        const label = index + 1 + ' · ' + (part ? part[1] : 'Свободно');
        cells.push(index === 5 ? '6 · MCU' : b(label, 'l-place', index, part?.[0] === l.part));
      }
      row(...cells);
    }
    title(current[1]);
    row(...current[2].map((label, i) => b(label, 'l-tier', i, draft[l.part] === i)));
    title('Разводка PCB');
    row(
      ...['Прямая', 'Разнесённые шины', 'Полигон земли'].map((label, i) =>
        b(label, 'l-route', i, draft.route === i),
      ),
    );
    note('Выпущено ревизий · ' + (p.board?.rev || 0));
    showRelease(s, p, 'board');
  }

  function sdkView(s, p, l) {
    title('Редактор псевдо-C');
    row(...Object.entries(templates).map(([key, [label]]) => b(label, 'l-template', key)));
    row(input('Исходный код примера SDK', l.code, 'l-code'));
    row(b('Проверить код', 'l-check'));
    if (l.result) note(l.result);
    title('Комплект разработчика');
    for (const key of ['sdk', 'drivers', 'libs', 'docs']) {
      row(tasks[key] + ' · ур. ' + (p[key] || 0) + '/' + maxLevel(key));
      showRelease(s, p, key);
    }
  }

  function benchView(p, l) {
    title('Стендовые испытания');
    const tests = Object.entries(benches).map(([key, label]) => b(label, 'l-test', key));
    row(...tests.slice(0, 3));
    row(...tests.slice(3));
    title('Журнал измерений');
    if (!l.logs.length) note('Подключите нужный стенд, чтобы получить первое измерение.');
    for (const log of l.logs) {
      row((log.good ? 'PASS' : 'FAIL') + ' · день ' + log.day + ' / ' + benches[log.key]);
      note(log.text);
    }
    row(b('Новая ревизия MCU', 'revise', p.id));
  }

  function view(s) {
    const p = selected(s);
    if (!p) {
      title('Лаборатория');
      note(
        'Выпустите первый микроконтроллер, чтобы спроектировать отладочную плату и проверить её на стенде.',
      );
      row(b('Разработать MCU', 'go', 'design'));
      return;
    }
    const l = prepare(p);
    title(p.name + ' · Лаборатория');
    for (let i = 0; i < s.products.length; i += 3) {
      row(
        ...s.products.slice(i, i + 3).map((item) => b(item.name, 'l-product', item.id, item === p)),
      );
    }
    row(
      b('Монтаж платы', 'l-tab', 'board', l.tab === 'board'),
      b('SDK и код', 'l-tab', 'sdk', l.tab === 'sdk'),
      b('Диагностика', 'l-tab', 'bench', l.tab === 'bench'),
    );
    if (l.job)
      note(tasks[l.job.type] + ' в работе · ещё ' + Math.max(0, l.job.end - s.day) + ' дн.');
    if (l.tab === 'board') boardView(s, p, l);
    if (l.tab === 'sdk') sdkView(s, p, l);
    if (l.tab === 'bench') benchView(p, l);
  }

  return { view, action, tick, issues };
})();

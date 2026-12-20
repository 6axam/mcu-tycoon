/* Engineering and R&D simulation. The renderer below reads the same tables as the simulation. */
const Design = (() => {
  const branches = {
    arch: [
      'Архитектуры',
      ['16-битное АЛУ', 'Ядра ARM', 'Многоядерная шина', 'Ядра RISC-V', 'Собственная ISA'],
    ],
    process: ['Техпроцессы', ['130 нм', '90 нм', '65 нм', '40 нм', '28 нм']],
    memory: [
      'Память',
      ['Банки SRAM', 'Кеш инструкций', 'Двухбанковая Flash', 'Кеш данных', 'Плотная SRAM'],
    ],
    radio: [
      'Радиосвязь',
      [
        'Радиотракт Zigbee',
        'Модем Wi-Fi',
        'Bluetooth LE',
        'Совместный радиотракт',
        'Калибровка радиотракта',
      ],
    ],
    io: [
      'Периферия',
      ['Шина CAN', 'USB Full Speed', 'Контроллер Ethernet', 'Матрица коммутации', 'Многоканальный DMA'],
    ],
    power: [
      'Энергосбережение',
      [
        'Глубокий сон',
        'Раздельное тактирование',
        'Удержание SRAM',
        'Домены питания',
        'Адаптивное напряжение',
      ],
    ],
    fab: [
      'Производство',
      [
        'Контроль пластин',
        'Статистика дефектов',
        'Коррекция масок',
        'Оптический контроль',
        'Сортировка кристаллов',
      ],
    ],
    software: [
      'Программное обеспечение',
      ['Базовая HAL', 'Генератор драйверов', 'Пакеты CMSIS', 'Отладка по трассе', 'Профилирование SDK'],
    ],
    testing: [
      'Тестирование',
      [
        'Проверка цепей',
        'Граничное сканирование',
        'Встроенный самотест',
        'Тепловые циклы',
        'Контроль старения',
      ],
    ],
    eda: [
      'Автоматизация',
      ['Библиотеки ячеек', 'Синтез логики', 'Анализ задержек', 'Авторазводка', 'Совместная верификация'],
    ],
  };
  const years = {
    arch: [2005, 2005, 2008, 2015, 2018],
    process: [2005, 2005, 2006, 2009, 2012],
    radio: [2005, 2005, 2010, 2013, 2016],
  };
  const dependencies = {
    arch3: 'eda2',
    arch5: 'eda4',
    process4: 'fab2',
    process5: 'fab3',
    radio4: 'power2',
    memory4: 'eda2',
    io5: 'arch2',
    testing5: 'fab2',
    eda5: 'testing3',
    software4: 'arch2',
  };
  const tech = Object.entries(branches).flatMap(([key, [, names]]) =>
    names.map((name, i) => ({
      id: key + (i + 1),
      key,
      level: i + 1,
      name,
      year: (years[key] || [2005, 2005, 2007, 2010, 2014])[i],
      rp: [13, 25, 41, 60, 80][i],
      cash: [1150, 2400, 4900, 8500, 14000][i],
      days: [13, 21, 35, 50, 70][i],
      req: [i ? key + i : null, dependencies[key + (i + 1)]].filter(Boolean),
    })),
  );
  const techById = Object.fromEntries(tech.map((t) => [t.id, t]));
  const effects = {
    arch: 'Открывает архитектуры и ускоряет вычисления.',
    process: 'Открывает более плотные техпроцессы.',
    memory: 'Увеличивает доступные объёмы памяти и плотность ячеек.',
    radio: 'Открывает интерфейсы связи и снижает потребление радиоблока.',
    io: 'Открывает новые контроллеры и каналы DMA.',
    power: 'Снижает активную мощность и открывает режимы сна.',
    fab: 'Увеличивает выход годных кристаллов.',
    software: 'Ускоряет разработку встроенного ПО для новых чипов.',
    testing: 'Повышает надёжность и качество отбраковки.',
    eda: 'Сокращает стоимость и время проектирования.',
  };
  function effect(s, key) {
    let n = 0;
    while (n < 5 && (s.tech || []).includes(key + (n + 1))) n++;
    return n;
  }
  const steps = ['Паспорт', 'Ядро', 'Периферия', 'Корпус', 'Проверка'];
  function base(s) {
    return {
      name: 'MC-' + String((s.products?.length || 0) + 1).padStart(2, '0'),
      series: 'Atlas',
      arch: '8-бит',
      bits: 8,
      cores: 1,
      mhz: 16,
      nm: 180,
      sram: 4,
      flash: 32,
      cache: 0,
      gpio: 16,
      adc: 2,
      dac: 0,
      pwm: 2,
      timers: 2,
      dma: 0,
      uart: 1,
      spi: 1,
      i2c: 1,
      can: 0,
      usb: 0,
      ethernet: 0,
      wifi: 0,
      bt: 0,
      zigbee: 0,
      energy: 'Баланс',
      sleep: 'Ожидание',
      pkg: 'QFN',
      pins: 32,
      temp: '−40…85 °C',
      testing: 1,
    };
  }
  function draft(s) {
    return (s.designDraft ||= { step: 0, spec: base(s), parent: null });
  }
  const bitsFor = (a) => (a === '8-бит' ? 8 : a === '16-бит' ? 16 : 32);
  const round = (n, d = 0) => Number(n.toFixed(d));
  function estimate(s, x, parent = null) {
    const mem = effect(s, 'memory'),
      eda = effect(s, 'eda'),
      qa = effect(s, 'testing'),
      fab = effect(s, 'fab');
    const radios = x.wifi * 9 + x.bt * 3 + x.zigbee * 2;
    const analog = x.adc * 0.22 + x.dac * 0.6;
    const io =
      x.gpio * 0.014 +
      x.uart * 0.12 +
      x.spi * 0.14 +
      x.i2c * 0.13 +
      x.can * 0.5 +
      x.usb * 0.75 +
      x.ethernet * 1.3 +
      x.dma * 0.22 +
      x.timers * 0.11 +
      x.pwm * 0.07;
    const core = x.cores * (x.bits / 8) ** 0.78 * (1 + x.mhz / 220);
    const storage = (x.sram * 0.078 + x.flash * 0.012 + x.cache * 0.12) / (1 + 0.055 * mem);
    const area = round(
      1.3 +
        (core + storage + io * 0.62) * (x.nm / 180) ** 1.45 +
        (analog + radios * 0.48) * (x.nm / 180) ** 0.35,
      2,
    );
    const energy = x.energy === 'Экономичный' ? 0.77 : x.energy === 'Турбо' ? 1.25 : 1;
    const sleep = x.sleep === 'Ожидание' ? 1 : x.sleep === 'Глубокий' ? 0.55 : 0.2;
    const power = round(
      ((7 +
        core * x.mhz * 0.37 * (x.nm / 180) ** 0.8 +
        storage * 0.63 +
        io * 0.53 +
        analog +
        (radios * 3.4) / (1 + effect(s, 'radio') * 0.06)) *
        energy) /
        (1 + 0.045 * effect(s, 'power')),
      1,
    );
    const perf = round(
      x.mhz *
        (x.bits / 8) ** 0.6 *
        (1 + 0.77 * (x.cores - 1)) *
        (1 + 0.065 * Math.log2(1 + x.cache)) *
        (0.99 + 0.025 * effect(s, 'arch')) *
        (0.85 + 0.15 * energy) *
        (1 + 0.025 * Math.log2(1 + x.sram / 4)),
    );
    const thermal = x.temp === '0…70 °C' ? 0 : x.temp === '−40…85 °C' ? 1 : 2;
    const pkg = x.pkg === 'DIP' ? 1.35 : x.pkg === 'BGA' ? 1.62 : 1;
    const complexity =
      core * 0.9 +
      Math.log2(1 + storage) +
      io * 0.9 +
      analog +
      radios * 1.2 +
      180 / x.nm +
      x.mhz / 75 +
      thermal * 0.5 +
      (1 - sleep) * 2 +
      (pkg - 1) * 2 +
      (x.arch === 'Своя ISA' ? 5 : 0);
    const yieldPct = Math.min(
      99,
      Math.max(
        43,
        96 - area * 0.42 - Math.log2(180 / x.nm) * 2 + fab * 1.2 + qa * 0.4 + x.testing * 0.33,
      ),
    );
    const reliability = Math.min(
      99,
      Math.max(
        40,
        76 +
          5 * x.testing +
          qa * 1.7 +
          thermal * 1.5 -
          complexity * 0.24 -
          power * 0.016 +
          (parent != null ? 2 : 0),
      ),
    );
    const cost = round(
      ((0.38 +
        area * 0.105 * (180 / x.nm) ** 0.67 +
        x.pins * 0.0068 * pkg +
        0.06 * x.testing +
        0.075 * thermal) *
        100) /
        yieldPct,
      2,
    );
    const engineering = 1 + 0.043 * skill(s, 'Инженер') + 0.035 * (s.equipment || 0) + 0.065 * eda;
    const validation = (1 + 0.1 * x.testing) / (1 + 0.025 * skill(s, 'Тестировщик'));
    const days = Math.max(
      6,
      Math.ceil(
        (((17 + complexity * 1.2) * validation) / engineering / (1 + 0.025 * effect(s, 'software'))) *
          (parent != null ? 0.72 : 1),
      ),
    );
    const budget =
      Math.ceil(
        ((5450 + complexity * 395 + x.testing * 470 + x.pins * 5) * (parent != null ? 0.69 : 1)) /
          (1 + 0.06 * eda) /
          50,
      ) * 50;
    return {
      area,
      power,
      perf,
      cost,
      reliability: round(reliability),
      yield: round(yieldPct, 1),
      days,
      budget,
      sleep: round((power * 0.065 * sleep) / (1 + 0.11 * effect(s, 'power')), 2),
      complexity: round(complexity),
    };
  }
  function options(s, key) {
    const lvl = (k) => effect(s, k);
    const all = {
      arch: [
        '8-бит',
        ...['16-бит', 'ARM', null, 'RISC-V', 'Своя ISA'].slice(0, lvl('arch')).filter(Boolean),
      ],
      cores: lvl('arch') >= 3 ? [1, 2, 4] : [1],
      mhz: [4, 8, 16, 24, 32, ...[48, 80, 120, 160, 240].slice(0, lvl('process'))],
      nm: [180, ...[130, 90, 65, 40, 28].slice(0, lvl('process'))],
      sram: [1, 2, 4, 8, 16, ...[32, 64, 128, 256, 512].slice(0, lvl('memory'))],
      flash: [8, 16, 32, 64, 128, ...[256, 512, 1024, 2048, 4096].slice(0, lvl('memory'))],
      cache: [0, ...[2, 4, 8, 16].slice(0, Math.max(0, lvl('memory') - 1))],
      gpio: [8, 16, 24, 32, 48, 64, 96],
      adc: [0, 2, 4, 8, 16],
      dac: [0, 1, 2],
      pwm: [0, 2, 4, 8, 16],
      timers: [1, 2, 4, 8],
      dma: [0, 1, 2, ...[4, 8].slice(0, lvl('io') >= 5 ? 2 : lvl('io') >= 2 ? 1 : 0)],
      uart: [0, 1, 2, 4],
      spi: [0, 1, 2, 4],
      i2c: [0, 1, 2],
      can: lvl('io') >= 1 ? [0, 1] : [0],
      usb: lvl('io') >= 2 ? [0, 1] : [0],
      ethernet: lvl('io') >= 3 ? [0, 1] : [0],
      zigbee: lvl('radio') >= 1 ? [0, 1] : [0],
      wifi: lvl('radio') >= 2 ? [0, 1] : [0],
      bt: lvl('radio') >= 3 ? [0, 1] : [0],
      energy: ['Экономичный', 'Баланс', 'Турбо'],
      sleep: [
        'Ожидание',
        ...['Глубокий', 'Удержание RAM'].slice(0, lvl('power') >= 3 ? 2 : lvl('power') >= 1 ? 1 : 0),
      ],
      pkg: ['DIP', 'QFN', 'BGA'],
      pins: [16, 24, 32, 48, 64, 100, 144],
      temp: ['0…70 °C', '−40…85 °C', '−40…125 °C'],
      testing: [0, 1, 2, 3],
    };
    return all[key];
  }
  const labels = {
    arch: 'Архитектура',
    cores: 'Ядра',
    mhz: 'Частота, МГц',
    nm: 'Техпроцесс, нм',
    sram: 'SRAM, КБ',
    flash: 'Flash, КБ',
    cache: 'Кеш, КБ',
    gpio: 'GPIO',
    adc: 'Входы АЦП',
    dac: 'Выходы ЦАП',
    pwm: 'Каналы ШИМ',
    timers: 'Таймеры',
    dma: 'Каналы DMA',
    uart: 'UART',
    spi: 'SPI',
    i2c: 'I²C',
    can: 'CAN',
    usb: 'USB',
    ethernet: 'Ethernet',
    zigbee: 'Zigbee',
    wifi: 'Wi-Fi',
    bt: 'Bluetooth LE',
    energy: 'Профиль мощности',
    sleep: 'Сон',
    pkg: 'Корпус',
    pins: 'Выводы',
    temp: 'Температура',
    testing: 'Тестирование',
  };
  const names = (key, v) =>
    key === 'testing'
      ? ['Минимальное', 'Базовое', 'Расширенное', 'Полное'][v]
      : ['can', 'usb', 'ethernet', 'zigbee', 'wifi', 'bt'].includes(key)
        ? v
          ? 'Вкл.'
          : 'Выкл.'
        : v;
  function fault(x) {
    if (!x.name.trim() || !x.series.trim()) return 'Введите название и серию.';
    if (x.gpio + 4 > x.pins) return 'Корпусу нужны выводы для всех GPIO и ещё четыре для питания.';
    if (x.pkg === 'DIP' && x.pins > 64) return 'Для DIP доступны корпуса до 64 выводов.';
    return '';
  }
  function canStart(s, t) {
    if (s.tech.includes(t.id)) return 'Изучено';
    if (t.req.some((id) => !s.tech.includes(id)))
      return (
        'Нужно изучить ' +
        t.req
          .filter((id) => !s.tech.includes(id))
          .map((id) => techById[id].name)
          .join(', ')
      );
    if (year(s) < t.year) return 'Доступно с ' + t.year + ' г.';
    if (s.research) return 'Лаборатория занята';
    if (s.rp < t.rp) return 'Не хватает очков исследований';
    if (s.cash < t.cash) return 'Не хватает средств';
    return '';
  }
  function tick(s) {
    s.rp = (s.rp || 0) + 0.3 + 0.12 * skill(s, 'Исследователь');
    if (s.research && s.research.end <= s.day) {
      if (!s.tech.includes(s.research.id)) s.tech.push(s.research.id);
      notify('Исследование завершено · ' + s.research.name);
      s.research = null;
    }
    if (s.development && s.development.end <= s.day) {
      const d = s.development;
      const p = {
        id: Math.max(0, ...s.products.map((p) => p.id)) + 1,
        name: d.spec.name,
        series: d.spec.series,
        spec: d.spec,
        stats: d.stats,
        parent: d.parent,
        stock: 0,
        sold: 0,
        price: Math.max(5, round(d.stats.cost * 2.4, 2)),
        release: s.day,
        sdk: 0,
        docs: 0,
        board: null,
      };
      s.products.push(p);
      s.development = null;
      s.lastDesign = s.selected = s.labProduct = p.id;
      notify('Готов микроконтроллер ' + p.name + ' · можно заказать партию');
    }
  }
  function revise(s, p) {
    if (!p) return;
    if (s.development) {
      notify('Дождитесь завершения текущей разработки');
      return;
    }
    const next = (p.revision || Number(p.name.match(/ rev\.(\d+)$/)?.[1]) || 1) + 1;
    s.designDraft = {
      step: 0,
      parent: p.id,
      spec: {
        ...base(s),
        ...p.spec,
        series: p.series,
        name: p.name.replace(/ rev\.\d+$/, '') + ' rev.' + next,
      },
    };
    go('design');
  }
  function chip(x) {
    const wide = x.pkg === 'DIP',
      l = wide ? 98 : 86,
      r = wide ? 178 : 190,
      top = 25,
      bottom = 115;
    const pins = Array.from({ length: Math.min(26, Math.ceil(x.pins / (wide ? 2 : 4))) }, (_, i) => {
      const f = (i + 0.5) / Math.min(26, Math.ceil(x.pins / (wide ? 2 : 4))),
        y = top + 5 + f * (bottom - top - 10),
        px = l + 5 + f * (r - l - 10);
      return (
        '<path d="M' +
        (l - 11) +
        ' ' +
        y +
        'h12 M' +
        r +
        ' ' +
        y +
        'h11 ' +
        (wide ? '' : 'M' + px + ' ' + (top - 10) + 'v11 M' + px + ' ' + bottom + 'v10') +
        '"/>'
      );
    }).join('');
    let tile = '';
    for (let i = 0; i < x.cores; i++)
      tile +=
        '<rect x="' +
        (109 + (i % 2) * 14) +
        '" y="' +
        (47 + Math.floor(i / 2) * 12) +
        '" width="12" height="10" rx="2" fill="#50dfc7"/>';
    for (let i = 0; i < Math.min(7, Math.round(Math.log2(x.flash))); i++)
      tile += '<path stroke="#7ca6e2" d="M144 ' + (47 + i * 3) + 'h19"/>';
    let tracks = '';
    for (let i = 0; i < 5; i++)
      tracks +=
        '<path d="M' +
        (l - 12) +
        ' ' +
        (38 + i * 13) +
        'h-' +
        (10 + i * 4) +
        'l-8 8H' +
        (19 + i * 2) +
        '"/><circle cx="' +
        (19 + i * 2) +
        '" cy="' +
        (46 + i * 13) +
        '" r="1.8"/><path d="M' +
        (r + 12) +
        ' ' +
        (36 + i * 14) +
        'h' +
        (8 + i * 2) +
        'l10 -10h' +
        (24 - i * 2) +
        '"/>';
    return (
      '<svg viewBox="0 0 276 141" role="img" aria-label="Кристалл ' +
      esc(x.name) +
      '" style="width:100%;max-height:160px;display:block;background:#102c3e;border-radius:8px"><defs><pattern id="mcu-grid" width="12" height="12" patternUnits="userSpaceOnUse"><path d="M0 12V0H12" fill="none" stroke="#264c5c" stroke-width=".55"/></pattern></defs><rect width="276" height="141" fill="url(#mcu-grid)"/><g stroke="#356271" stroke-width="1.1" fill="none">' +
      tracks +
      '</g><g stroke="#b3bfd4" stroke-width="2.7">' +
      pins +
      '</g><rect x="' +
      l +
      '" y="' +
      top +
      '" width="' +
      (r - l) +
      '" height="90" rx="7" fill="#1a2538" stroke="#7091a3" stroke-width="1.5"/><rect x="' +
      (l + 4) +
      '" y="29" width="' +
      (r - l - 8) +
      '" height="81" rx="5" fill="#25344a" stroke="#374b62"/><circle cx="' +
      (l + 10) +
      '" cy="36" r="2.5" fill="#b5c5d1"/><rect x="105" y="43" width="62" height="27" rx="2" fill="#133a47" stroke="#477d82"/>' +
      tile +
      '<text x="138" y="84" text-anchor="middle" fill="#ecf8fc" font-size="9" font-family="monospace">' +
      esc(x.name.slice(0, 13)) +
      '</text><text x="138" y="97" text-anchor="middle" fill="#a9c3ce" font-size="6.6" font-family="monospace">' +
      x.bits +
      ' BIT · ' +
      x.nm +
      ' NM</text>' +
      (x.wifi || x.bt || x.zigbee
        ? '<path d="M199 26q12 0 12 12m-12-7q7 0 7 7" stroke="#f6bd75" fill="none" stroke-width="2"/>'
        : '') +
      '</svg>'
    );
  }
  const styling =
    '<style>.de-layout{display:grid;grid-template-columns:minmax(175px,.72fr) minmax(240px,1.4fr);gap:14px;align-items:start}.de-head,.de-nav,.de-btns,.de-fields,.de-stats,.de-tree{display:flex;flex-wrap:wrap;gap:8px}.de-head,.de-btns{justify-content:space-between;align-items:center}.de-head h2,.de-layout h3{margin:4px 0 10px}.de-nav{margin:8px 0 14px;gap:4px}.de-nav button{flex:1;padding:5px 7px;min-height:32px}.de-fields{margin:9px 0 16px}.de-fields label{flex:1 1 128px;min-width:0;display:grid;gap:4px;color:#b6cddd;font-size:.84em}.de-fields input,.de-fields select{color:#f2faff;background:#163449;border:1px solid #447082;border-radius:6px;padding:8px;width:100%;min-width:0;box-sizing:border-box;font:inherit}.de-stats{margin:10px 0;gap:6px 16px}.de-stats span{display:grid;gap:3px;flex:1 0 68px;color:#abc2cf;font-size:.78em}.de-stats b{font-size:1.24em;color:#e6f8fa}.de-tree{margin:10px 0}.de-tree button{min-height:32px}.de-node{border-left:2px solid #497287;padding:8px 12px;margin:0 0 3px;background:#18374a}.de-node.done{border-color:#44e0cb}.de-node strong{color:#e4f3f6}.de-node small{display:block;color:#adcad7;margin:4px 0}.de-progress{display:block;width:100%;height:9px;accent-color:#44e0cb;margin:10px 0}.de-note{font-size:.86em;color:#bad0dc}.de-warning{color:#ffc487}.de-science{padding:0 4px}.de-active{background:#285565!important;color:#a4ffec!important;border-color:#59c6b2!important}@media(max-width:560px){.de-layout{grid-template-columns:1fr}.de-preview svg{max-height:102px!important}.de-nav button{font-size:11px}}</style>';
  function stat(label, value) {
    return '<span>' + label + '<b>' + value + '</b></span>';
  }
  function stats(x, t) {
    return (
      '<div class="de-stats">' +
      [
        ['Ядро', t.perf + ' MIPS'],
        ['Мощность', t.power + ' мВт'],
        ['Кристалл', t.area + ' мм²'],
        ['Себестоимость', '$' + t.cost.toFixed(2)],
        ['Выход годных', t.yield + '%'],
        ['Надёжность', t.reliability + '%'],
      ]
        .map((v) => stat(...v))
        .join('') +
      '</div>'
    );
  }
  function progress(s, j) {
    return (
      '<progress class="de-progress" max="' +
      Math.max(1, j.end - j.start) +
      '" value="' +
      Math.max(0, s.day - j.start) +
      '"></progress><span class="de-note">Осталось ' +
      Math.max(0, j.end - s.day) +
      ' дн.</span>'
    );
  }
  function field(s, x, key) {
    if (key === 'name' || key === 'series')
      return (
        '<label>' +
        (key === 'name' ? 'Название' : 'Серия') +
        '<input maxlength="28" autocomplete="off" data-design-field="' +
        key +
        '" value="' +
        esc(x[key]) +
        '"></label>'
      );
    const list = options(s, key);
    return (
      '<label>' +
      labels[key] +
      '<select data-design-field="' +
      key +
      '" ' +
      (list.length === 1 ? 'disabled' : '') +
      '>' +
      list
        .map(
          (v) =>
            '<option value="' +
            esc(String(v)) +
            '" ' +
            (x[key] === v ? 'selected' : '') +
            '>' +
            esc(String(names(key, v))) +
            '</option>',
        )
        .join('') +
      '</select></label>'
    );
  }
  let bound = null;
  function design(s) {
    const dev = s.development;
    if (dev)
      return (
        '<h2>Разработка MCU</h2><div class="de-layout"><div class="panel">' +
        chip(dev.spec) +
        stats(dev.spec, dev.stats) +
        '</div><div class="panel"><h3>' +
        esc(dev.name) +
        '</h3><p>Команда готовит проект к передаче на фабрику.</p>' +
        progress(s, dev) +
        '<div class="de-btns">' +
        btn('В офис', 'd-office') +
        '</div></div></div>'
      );
    const d = draft(s),
      x = d.spec,
      t = estimate(s, x, d.parent);
    const step = d.step,
      f = fault(x);
    const groups = [
      ['name', 'series'],
      ['arch', 'cores', 'mhz', 'nm', 'sram', 'flash', 'cache'],
      [
        'gpio',
        'adc',
        'dac',
        'pwm',
        'timers',
        'dma',
        'uart',
        'spi',
        'i2c',
        'can',
        'usb',
        'ethernet',
        'wifi',
        'bt',
        'zigbee',
      ],
      ['energy', 'sleep', 'pkg', 'pins', 'temp', 'testing'],
      [],
    ];
    const last = s.products.find((p) => p.id === s.lastDesign);
    return (
      '<div class="de-head"><h2>' +
      (d.parent != null ? 'Ревизия MCU' : 'Разработка MCU') +
      '</h2>' +
      (last ? btn('На фабрику · ' + last.name, 'd-factory') : '') +
      '</div><div class="de-nav">' +
      steps
        .map((l, i) => btn(i + 1 + ' · ' + l, 'd-step', String(i), i === step ? 'de-active' : ''))
        .join('') +
      '</div><div class="de-layout"><div class="panel de-preview">' +
      chip(x) +
      stats(x, t) +
      '</div><section class="panel"><h3>' +
      steps[step] +
      '</h3>' +
      (step < 4
        ? '<div class="de-fields">' + groups[step].map((k) => field(s, x, k)).join('') + '</div>'
        : '<p><strong>' +
          esc(x.name) +
          '</strong> · ' +
          esc(x.series) +
          '<br>' +
          esc(x.arch) +
          ' · ' +
          x.cores +
          ' × ' +
          x.mhz +
          ' МГц · ' +
          x.nm +
          ' нм · ' +
          x.pkg +
          '-' +
          x.pins +
          '</p><div class="de-stats">' +
          stat('Память', x.sram + ' / ' + x.flash + ' КБ') +
          stat('Сон', t.sleep + ' мВт') +
          stat('Сложность', t.complexity) +
          '</div>') +
      '<p class="de-note">' +
      t.days +
      ' дн. разработки · ' +
      money(t.budget) +
      '</p>' +
      (step === 4 && (f || s.cash < t.budget)
        ? '<p class="de-warning">' + (f || 'Не хватает средств на разработку.') + '</p>'
        : '') +
      '<div class="de-btns">' +
      (step > 0 ? btn('Назад', 'd-step', String(step - 1)) : '') +
      (step < 4
        ? btn('Далее →', 'd-step', String(step + 1), 'primary')
        : btn('Начать разработку', 'd-start', '', 'primary')) +
      '</div></section></div>'
    );
  }
  function research(s) {
    const current = branches[s.researchBranch] ? s.researchBranch : 'arch';
    return (
      '<section class="de-science"><div class="de-head"><h2>Лаборатория исследований</h2><b>' +
      Math.floor(s.rp) +
      ' ОИ</b></div>' +
      (s.research
        ? '<div class="panel"><strong>' +
          esc(s.research.name) +
          '</strong>' +
          progress(s, s.research) +
          '</div>'
        : '') +
      '<div class="de-tree">' +
      Object.entries(branches)
        .map(([key, [name]]) =>
          btn(name + ' ' + effect(s, key) + '/5', 'd-branch', key, current === key ? 'de-active' : ''),
        )
        .join('') +
      '</div><p class="de-note">' +
      effects[current] +
      '</p>' +
      tech
        .filter((t) => t.key === current)
        .map((t) => {
          const reason = canStart(s, t),
            done = s.tech.includes(t.id),
            days = researchDays(s, t);
          return (
            '<div class="de-node ' +
            (done ? 'done' : '') +
            '"><div class="de-head"><strong>' +
            t.level +
            ' · ' +
            esc(t.name) +
            '</strong>' +
            (reason
              ? '<span class="de-note">' +
                (s.research?.id === t.id ? 'В работе' : esc(reason)) +
                '</span>'
              : btn('Исследовать', 'd-research', t.id, 'primary')) +
            '</div><small>' +
            t.rp +
            ' ОИ · ' +
            money(t.cash) +
            ' · ' +
            days +
            ' дн. · с ' +
            t.year +
            ' г.</small></div>'
          );
        })
        .join('') +
      '</section>'
    );
  }
  function researchDays(s, t) {
    return Math.max(
      4,
      Math.ceil(t.days / (1 + 0.07 * skill(s, 'Исследователь') + 0.055 * (s.equipment || 0))),
    );
  }
  function view(s, page) {
    bound = s;
    return styling + (page === 'research' ? research(s) : design(s));
  }
  function action(s, a, arg = '') {
    if (!a.startsWith('d-')) return false;
    if (a === 'd-office' || a === 'd-factory') {
      if (a === 'd-factory') s.selected = s.lastDesign;
      go(a === 'd-office' ? 'home' : 'factory');
      return true;
    }
    if (a === 'd-step' && !s.development)
      draft(s).step = Math.max(0, Math.min(4, parseInt(arg, 10) || 0));
    if (a === 'd-branch' && branches[arg]) s.researchBranch = arg;
    if (a === 'd-start' && !s.development) {
      const d = draft(s),
        x = { ...d.spec, name: d.spec.name.trim(), series: d.spec.series.trim() },
        t = estimate(s, x, d.parent),
        msg = fault(x);
      if (msg) notify(msg);
      else if (s.products.some((p) => p.name === x.name && p.series === x.series))
        notify('В этой серии уже есть чип с таким названием.');
      else if (spend(s, t.budget, 'Разработка ' + x.name)) {
        s.development = {
          name: x.name,
          spec: x,
          stats: t,
          parent: d.parent,
          start: s.day,
          end: s.day + t.days,
        };
        s.designDraft = null;
        notify('Начата разработка ' + x.name);
      }
    }
    if (a === 'd-research' && techById[arg]) {
      const t = techById[arg],
        reason = canStart(s, t);
      if (reason) notify(reason);
      else if (spend(s, t.cash, 'Исследование ' + t.name)) {
        s.rp -= t.rp;
        s.research = { id: t.id, name: t.name, start: s.day, end: s.day + researchDays(s, t) };
        notify('Начато исследование · ' + t.name);
      }
    }
    return true;
  }
  function edit(e) {
    const el = e.target,
      k = el.dataset?.designField;
    if (!k || !bound || bound.development) return;
    const x = draft(bound).spec;
    if (k === 'name' || k === 'series') {
      x[k] = el.value.slice(0, 28);
      if (e.type === 'input') {
        const preview = document.querySelector('.de-preview svg');
        if (preview) preview.outerHTML = chip(x);
      }
      return;
    }
    if (e.type === 'change') {
      const v = options(bound, k)?.find((o) => String(o) === el.value);
      if (v === undefined) return;
      x[k] = v;
      if (k === 'arch') x.bits = bitsFor(v);
      if (typeof render === 'function') render();
    }
  }
  if (typeof document !== 'undefined') {
    document.addEventListener('input', edit);
    document.addEventListener('change', edit);
  }
  return { view, action, tick, revise, effect, estimate, tech, base };
})();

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
      [
        'Шина CAN',
        'USB Full Speed',
        'Контроллер Ethernet',
        'Матрица коммутации',
        'Многоканальный DMA',
      ],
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
      [
        'Базовая HAL',
        'Генератор драйверов',
        'Пакеты CMSIS',
        'Отладка по трассе',
        'Профилирование SDK',
      ],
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
      [
        'Библиотеки ячеек',
        'Синтез логики',
        'Анализ задержек',
        'Авторазводка',
        'Совместная верификация',
      ],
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
  const steps = ['Паспорт', 'Платформа', 'Память и I/O', 'Корпус и QA', 'Сводка'];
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
  const launchPrice = (t) => Math.max(5, round(t.cost * 2.4, 2));
  const minPrice = 0.25;
  const maxPrice = 999.99;
  const clampPrice = (price) => Math.max(minPrice, Math.min(maxPrice, round(price, 2)));
  const configuredPrice = (design, stats) =>
    Number.isFinite(design.price) ? clampPrice(design.price) : launchPrice(stats);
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
        (((17 + complexity * 1.2) * validation) /
          engineering /
          (1 + 0.025 * effect(s, 'software'))) *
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
        ...['Глубокий', 'Удержание RAM'].slice(
          0,
          lvl('power') >= 3 ? 2 : lvl('power') >= 1 ? 1 : 0,
        ),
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
        price: configuredPrice(d, d.stats),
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
  const groups = [
    [['Идентификация продукта', 'name', 'series']],
    [
      ['Вычислительная платформа', 'arch', 'cores', 'mhz', 'nm'],
      ['Питание', 'energy', 'sleep'],
    ],
    [
      ['Память', 'sram', 'flash', 'cache'],
      ['Сигналы и управление', 'gpio', 'adc', 'dac', 'pwm', 'timers', 'dma'],
      ['Проводные интерфейсы', 'uart', 'spi', 'i2c', 'can', 'usb', 'ethernet'],
      ['Радиоинтерфейсы', 'wifi', 'bt', 'zigbee'],
    ],
    [
      ['Корпус и выводы', 'pkg', 'pins'],
      ['Рабочая среда и контроль', 'temp', 'testing'],
    ],
    [],
  ];
  const stepTips = [
    'Название отличает чип, серия объединяет модели и ревизии.',
    'Ядро и техпроцесс задают производительность. Профиль мощности влияет на расход энергии.',
    'Выбери память и нужные интерфейсы. Дополнительные блоки увеличивают площадь кристалла.',
    'Сверь число выводов с GPIO и выбери уровень испытаний.',
    'Сверь характеристики и бюджет перед запуском разработки.',
  ];

  function reviewIssue(s, x, t) {
    const msg = fault(x);
    if (msg) return { msg, step: !x.name.trim() || !x.series.trim() ? 0 : 3 };
    if (s.products.some((p) => p.name === x.name.trim() && p.series === x.series.trim()))
      return { msg: 'В этой серии уже есть чип с таким названием.', step: 0 };
    if (s.cash < t.budget) return { msg: 'Не хватает средств на разработку.', step: null };
    return null;
  }

  const creatorTabs = [
    ['Паспорт', 'design'],
    ['Платформа', 'bolt'],
    ['Память / I/O', 'factory'],
    ['Корпус', 'lab'],
    ['Цена', 'cash'],
  ];

  function priceButtons(price) {
    return {
      priceDown: price > minPrice ? b('− $0.10', 'd-price', '-0.10') : null,
      priceUp: price < maxPrice ? b('+ $0.10', 'd-price', '0.10') : null,
      priceDownLarge: price > minPrice ? b('− $1', 'd-price', '-1') : null,
      priceUpLarge: price < maxPrice ? b('+ $1', 'd-price', '1') : null,
    };
  }

  function creatorField(s, x, key) {
    if (key === 'name' || key === 'series') {
      const label = key === 'name' ? 'Название' : 'Серия';
      return { label, value: x[key], current: input(label, x[key], 'd-edit-' + key), prev: null, next: null };
    }
    const values = options(s, key);
    const index = values.indexOf(x[key]);
    const value = String(names(key, x[key]));
    const choice = (v, on = false) =>
      v === undefined ? null : b(String(names(key, v)), 'd-set-' + key, String(v), on);
    return {
      label: labels[key],
      value,
      current: values.length > 1 && index >= 0 ? choice(values[index], true) : null,
      prev: index > 0 ? choice(values[index - 1]) : null,
      next: index < values.length - 1 && (index >= 0 || values.length > 1) ? choice(values[index + 1]) : null,
    };
  }

  function creator(s) {
    if (s.development) return null;
    const d = draft(s), x = d.spec, t = estimate(s, x, d.parent);
    const rawStep = Number(d.step);
    const step = Number.isInteger(rawStep) && rawStep >= 0 && rawStep < steps.length ? rawStep : 0;
    const stage = step === 0 ? 'identity' : step === steps.length - 1 ? 'price' : 'options';
    const pricing = stage === 'price';
    const price = configuredPrice(d, t);
    const issue = pricing ? reviewIssue(s, x, t) : null;
    const groupViews = groups[step].map(([title, ...keys]) => ({
      title,
      fields: keys.map((key) => creatorField(s, x, key)),
    }));
    return {
      step,
      total: steps.length,
      tabs: creatorTabs.map(([label, icon], i) => b(label, 'd-step', i, i === step, icon)),
      name: x.name,
      series: x.series,
      arch: x.arch,
      pkg: x.pkg,
      budget: t.budget,
      cost: t.cost,
      days: t.days,
      perf: t.perf,
      power: t.power,
      price,
      minPrice,
      margin: round(price - t.cost, 2),
      issue: issue?.msg || '',
      fields: groupViews.flatMap((group) => group.fields),
      groups: groupViews,
      ...(stage === 'identity'
        ? { packages: options(s, 'pkg').map((pkg) => b(pkg, 'd-set-pkg', pkg, pkg === x.pkg)) }
        : {}),
      actions: {
        back: step ? b('Назад', 'd-step', step - 1, false, 'back') : b('В офис', 'd-office', '', false, 'back'),
        next: pricing ? null : b('Далее', 'd-step', step + 1, true),
        start: pricing && !issue ? b('Начать разработку', 'd-start', '', true) : null,
        fix: !issue
          ? null
          : issue.step == null
            ? b('В офис', 'd-office')
            : b('Исправить: ' + steps[issue.step], 'd-step', issue.step),
        priceEdit: pricing ? input('Оптовая цена', price.toFixed(2), 'd-price-set') : null,
        ...(pricing
          ? priceButtons(price)
          : { priceDown: null, priceUp: null, priceDownLarge: null, priceUpLarge: null }),
      },
      stage,
    };
  }

  function stats(t) {
    row(
      'Ядро · ' + t.perf + ' MIPS',
      'Мощность · ' + t.power + ' мВт',
      'Кристалл · ' + t.area + ' мм²',
    );
    row(
      'Себестоимость · $' + t.cost.toFixed(2),
      'Выход годных · ' + t.yield + '%',
      'Надёжность · ' + t.reliability + '%',
    );
  }
  function progress(s, job) {
    const days = Math.max(0, job.end - s.day);
    const percent = Math.min(
      100,
      Math.max(0, Math.floor((100 * (s.day - job.start)) / Math.max(1, job.end - job.start))),
    );
    row(
      'Готово ' + percent + '%',
      'Осталось ' + days + ' дн.',
      'Завершение · ' + dateLabel(job.end),
    );
  }
  function field(s, x, key) {
    const values = options(s, key);
    const value = String(names(key, x[key]));
    if (values.length === 1) {
      row(labels[key], value);
      return;
    }
    const choice = (v) => b(String(names(key, v)), 'd-set-' + key, String(v), v === x[key]);
    if (values.length <= 3) {
      row(labels[key], ...values.map(choice));
      return;
    }
    note(labels[key] + ' · ' + value);
    for (let i = 0; i < values.length; i += 4) row(...values.slice(i, i + 4).map(choice));
  }

  function summary(x, t) {
    title('Спецификация');
    note(x.arch + ' · ' + x.cores + ' × ' + x.mhz + ' МГц · ' + x.nm + ' нм');
    row('SRAM · ' + x.sram + ' КБ', 'Flash · ' + x.flash + ' КБ', 'Кеш · ' + x.cache + ' КБ');
    row(x.pkg + '-' + x.pins, x.gpio + ' GPIO', x.temp);
    note('Сон: ' + x.sleep + ' · ' + t.sleep + ' мВт. Испытания: ' + names('testing', x.testing) + '.');
    title('Прогноз характеристик');
    stats(t);
  }

  function design(s) {
    if (s.development) {
      const job = s.development;
      title('Разработка MCU · ' + job.name);
      note('Команда готовит проект к передаче на фабрику.');
      progress(s, job);
      stats(job.stats);
      row(b('В офис', 'go', 'home'));
      return;
    }
    const d = draft(s),
      x = d.spec,
      step = steps[d.step] ? Number(d.step) : 0;
    const t = estimate(s, x, d.parent);
    const parent = s.products.find((p) => p.id === d.parent);
    const last = s.products.find((p) => p.id === s.lastDesign);
    const reviewing = step === steps.length - 1;
    title(
      (d.parent != null ? 'Ревизия MCU' : 'Новый MCU') +
        ' · ' +
        (step + 1) +
        '/' +
        steps.length +
        ' · ' +
        steps[step],
    );
    const stageLabels = ['Паспорт', 'Платформа', 'Память / I/O', 'Корпус', 'Сводка'];
    row(...stageLabels.map((label, i) => b(i + 1 + '. ' + label, 'd-step', String(i), i === step)));
    const navigation = [];
    if (step > 0) navigation.push(b('Назад', 'd-step', String(step - 1)));
    if (!reviewing) navigation.push(b('Далее', 'd-step', String(step + 1), true));
    const economics = () =>
      row(
        money(t.budget) + ' разработка',
        t.days + ' дн.',
        '$' + configuredPrice(d, t).toFixed(2) + ' / шт. старт',
      );
    if (reviewing) {
      note(
        (x.name.trim() || 'Без названия') +
          ' · ' +
          (x.series.trim() || 'Без серии') +
          (parent ? ' · на базе ' + parent.name : ''),
      );
      economics();
      const price = configuredPrice(d, t);
      const arrows = priceButtons(price);
      row(...[arrows.priceDown, '$' + price.toFixed(2) + ' / шт.', arrows.priceUp].filter(Boolean));
      const issue = reviewIssue(s, x, t);
      if (issue) {
        note(issue.msg);
        if (issue.step == null) row(b('В офис', 'go', 'home'));
        else row(b('Исправить: ' + steps[issue.step], 'd-step', String(issue.step)));
      } else {
        row(b('Начать разработку', 'd-start', '', true));
        note('После запуска редактирование закрывается до завершения разработки.');
      }
      row(...navigation);
      summary(x, t);
      row('План выпуска · ' + dateLabel(s.day + t.days), 'Сложность · ' + t.complexity);
    } else if (step === 0) {
      const identity = groups[0][0].slice(1);
      row(...identity.map((key) => input(key === 'name' ? 'Название' : 'Серия', x[key], 'd-edit-' + key)));
      row(...navigation);
      economics();
      if (parent) note('На базе ' + parent.name);
      note(stepTips[step]);
    } else {
      economics();
      row(...navigation);
      for (const [heading, ...keys] of groups[step]) {
        title(heading);
        for (const key of keys) field(s, x, key);
      }
      row(t.perf + ' MIPS', t.power + ' мВт', t.reliability + '% надёжность');
      note(stepTips[step]);
      row(...navigation);
    }
    if (last) row(b('На фабрику · ' + last.name, 'd-factory'));
  }
  function research(s) {
    const current = branches[s.researchBranch] ? s.researchBranch : 'arch';
    title('Лаборатория исследований · ' + Math.floor(s.rp) + ' ОИ');
    if (s.research) {
      note('В работе · ' + s.research.name);
      progress(s, s.research);
    }
    const buttons = Object.entries(branches).map(([key, [name]]) =>
      b(name + ' ' + effect(s, key) + '/5', 'd-branch', key, current === key),
    );
    for (let i = 0; i < buttons.length; i += 2) row(...buttons.slice(i, i + 2));
    note(effects[current]);
    for (const t of tech.filter((t) => t.key === current)) {
      const reason = canStart(s, t);
      row(
        t.level + ' · ' + t.name,
        reason
          ? s.research?.id === t.id
            ? 'В работе'
            : reason
          : b('Исследовать', 'd-research', t.id),
      );
      note(
        t.rp + ' ОИ · ' + money(t.cash) + ' · ' + researchDays(s, t) + ' дн. · с ' + t.year + ' г.',
      );
    }
  }
  function researchDays(s, t) {
    return Math.max(
      4,
      Math.ceil(t.days / (1 + 0.07 * skill(s, 'Исследователь') + 0.055 * (s.equipment || 0))),
    );
  }
  function view(s, page) {
    if (page === 'research') research(s);
    else design(s);
  }
  function action(s, a, arg = '') {
    if (!a.startsWith('d-')) return false;
    if (!s.development && (a === 'd-edit-name' || a === 'd-edit-series'))
      draft(s).spec[a.slice(7)] = String(arg).slice(0, 28);
    if (!s.development && a.startsWith('d-set-')) {
      const key = a.slice(6);
      const value = options(s, key)?.find((v) => String(v) === arg);
      if (value !== undefined) {
        const spec = draft(s).spec;
        spec[key] = value;
        if (key === 'arch') spec.bits = bitsFor(value);
      }
    }
    if (!s.development && (a === 'd-price' || a === 'd-price-set')) {
      const d = draft(s);
      const n = Number(arg);
      if (Number(d.step) === steps.length - 1 && String(arg).trim() && Number.isFinite(n)) {
        if (a === 'd-price-set') d.price = clampPrice(n);
        else if ([0.01, 0.1, 1].includes(Math.abs(n))) {
          const stats = estimate(s, d.spec, d.parent);
          d.price = clampPrice(configuredPrice(d, stats) + n);
        }
      }
    }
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
        if (Number.isFinite(d.price)) s.development.price = configuredPrice(d, t);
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
  return { view, creator, action, tick, revise, effect, estimate, tech, base };
})();

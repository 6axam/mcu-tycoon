function factoryView(s) {
  const p = s.products.find((x) => x.id === s.selected) || s.products.at(-1);
  title('Контрактные фабрики');
  if (!p) {
    note(
      s.development
        ? 'До завершения разработки ' + (s.development.end - s.day) + ' дн.'
        : 'Сначала разработайте микроконтроллер.',
    );
    return row(b('Разработка', 'go', 'design'));
  }
  for (let j = 0; j < s.products.length; j += 4)
    row(...s.products.slice(j, j + 4).map((x) => b(x.name, 'product', x.id, p === x)));
  let i = s.fab ?? 0;
  if (p.spec.nm < fabs[i].min) i = s.fab = fabs.findIndex((f) => p.spec.nm >= f.min);
  const n = s.qty || 5000,
    q = quote(s, p, i, n);
  row(p.spec.nm + ' нм', 'Склад  ' + p.stock, 'Продано  ' + p.sold, 'Брак  ' + (p.scrap || 0));
  row(
    b('− $0.25', 'price', p.id + ',-0.25'),
    'Цена $' + p.price.toFixed(2),
    b('+ $0.25', 'price', p.id + ',0.25'),
    b('Новая ревизия', 'revise', p.id),
    b('Плата и SDK', 'go', 'lab'),
  );
  row(
    ...fabs.map((f, j) =>
      p.spec.nm >= f.min
        ? b(f.name + ' · ' + f.capacity + ' шт./день', 'fab', j, i === j)
        : f.name + ' · от ' + f.min + ' нм',
    ),
  );
  row(...[1000, 5000, 10000, 25000, 50000].map((x) => b(x, 'qty', x, n === x)));
  if (q.shortage) note('Дефицит подложек · +8 дней и 12% к стоимости');
  note(
    'Оснастка ' +
      money(q.setup) +
      '   /   Годных ' +
      q.good +
      ' из ' +
      n +
      '   /   ' +
      (q.end - s.day) +
      ' дн.   /   Маржа ' +
      money(q.good * p.price - q.total),
  );
  row(b('Заказать за ' + money(q.total), 'order', p.id, true));
  title('Поставки · ' + s.queue.length);
  for (const x of s.queue)
    note(
      s.products.find((t) => t.id === x.id).name +
        ' · ' +
        fabs[x.fab].name +
        ' · ' +
        x.good +
        ' шт. через ' +
        (x.end - s.day) +
        ' дн.',
    );
}
function companyView(s) {
  const tab = s.section || 'Команда',
    c = s.contract;
  row(...['Команда', 'Офис', 'Продвижение', 'Финансы'].map((t) => b(t, 'section', t, tab === t)));
  if (tab === 'Команда') {
    title('Найм за $600 · занято ' + s.staff.length + ' из ' + (2 + 4 * s.office) + ' мест');
    roles.forEach((r, i) => row(r, money(salaries[i]) + ' / мес.', b('Нанять', 'hire', i)));
    s.staff.forEach((w, i) =>
      row(w.name, w.role, 'Опыт ' + Math.floor(w.xp) + '%', b('Уволить', 'fire', i)),
    );
  } else if (tab === 'Офис') {
    title(offices[s.office] + ' · ' + (2 + 4 * s.office) + ' мест');
    if (s.office < 3)
      row(b(offices[s.office + 1] + ' · +4 места · ' + money(18000 * 3 ** s.office), 'office'));
    title('Оборудование · ' + s.equipment + '/3');
    note('Каждый уровень ускоряет исследования и разработку. Обслуживание $220 в месяц.');
    if (s.equipment < 3)
      row(
        b(
          ['Логический анализатор', 'Зондовая станция', 'Кластер САПР'][s.equipment] +
            ' · ' +
            money(5500 * 3 ** s.equipment),
          'equip',
        ),
      );
  } else if (tab === 'Продвижение') {
    title('Реклама · +35% интереса на 30 дней');
    row(
      s.promo > s.day
        ? 'Осталось ' + (s.promo - s.day) + ' дн.'
        : b('Запустить за $2 300', 'promo'),
    );
    title('Дистрибьютор · 30 дней');
    note(
      c
        ? 'Продайте ещё ' +
            c.left +
            ' шт. за ' +
            (c.end - s.day) +
            ' дн. Премия ' +
            money(c.reward) +
            ' / штраф ' +
            money(c.fine)
        : 'Премия $0.75 за единицу плана, штраф за срыв $0.30.',
    );
    if (!c) row(...[3000, 8000, 20000].map((n) => b('Подписать на ' + n + ' шт.', 'contract', n)));
  } else {
    title('Кредит ' + money(s.debt) + ' · 1,2% за 30 дней');
    row(
      s.debt < 100000 ? b('Взять $25 000', 'borrow') : 'Лимит достигнут',
      s.debt ? b('Вернуть $25 000', 'repay') : 'Нет долга',
    );
    note('Расходы ' + money(overhead(s)) + ' в день. Банкротство после 30 дней в минусе.');
    for (const x of [{ cash: s.cash, flow: s.flow }, ...s.book]) {
      title((x.day ? dateLabel(x.day) : 'Текущий период') + ' · ' + money(x.cash));
      for (const [k, n] of Object.entries(x.flow)) row(k, money(n));
    }
  }
}

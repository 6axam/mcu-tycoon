function factoryView(s) {
  const p = s.products.find((x) => x.id === s.selected) || s.products.at(-1);
  if (!p)
    return (
      '<section class="panel"><h2>Контрактные фабрики</h2>' +
      (s.development
        ? 'Проект будет готов через ' + (s.development.end - s.day) + ' дн.'
        : 'Для первой партии нужен готовый микроконтроллер.') +
      ' ' +
      btn('К разработке', 'go', 'design', 'primary') +
      '</section>'
    );
  let i = s.fab ?? 0;
  if (p.spec.nm < fabs[i].min) i = s.fab = fabs.findIndex((f) => p.spec.nm >= f.min);
  const n = s.qty || 5000,
    q = quote(s, p, i, n);
  return `<div class="row"><h2>Производство</h2>${s.products.map((x) => btn(x.name, 'product', x.id, p === x ? 'primary' : '')).join('')}</div>
 <div class="grid"><section class="panel list"><h3>${esc(p.name)} · ${p.spec.nm} нм</h3>
 <div class="row">На складе <b class="good">${p.stock}</b> Продано <b>${p.sold}</b> Брак <b>${p.scrap || 0}</b></div>
 <div class="row">Цена ${btn('−', 'price', p.id + ',-0.25')}<b>$${p.price.toFixed(2)}</b>${btn('+', 'price', p.id + ',0.25')}</div>
 <small>Продажи начинаются автоматически после поставки.</small>
 <div class="row">${btn('Новая ревизия', 'revise', p.id)}${btn('Плата и SDK', 'go', 'lab')}</div>
 <h3>Очередь поставок</h3>${s.queue.map((x) => '<div>' + esc(s.products.find((t) => t.id === x.id).name) + ' · ' + fabs[x.fab].name + ' · ' + x.good + ' шт. через ' + (x.end - s.day) + ' дн.' + (x.start > s.day ? ' (в очереди)' : '') + '</div>').join('') || '<span class="muted">Нет заказов</span>'}</section>
 <section class="panel list"><h3>Заказать партию</h3>
 ${fabs.map((f, j) => (p.spec.nm >= f.min ? btn(f.name + ' · ' + f.capacity + ' шт./день', 'fab', j, i === j ? 'primary' : '') : '<small>' + f.name + ' · от ' + f.min + ' нм</small>')).join('')}
 <div class="row">${[1000, 5000, 10000, 25000, 50000].map((x) => btn(x, 'qty', x, n === x ? 'primary' : '')).join('')}</div>
 ${q.shortage ? '<b class="bad">Дефицит подложек · +8 дней и 12% к партии</b>' : ''}
 <div>Оснастка ${money(q.setup)} · годных ${q.good} из ${n} · ${q.end - s.day} дн.</div>
 <div class="${q.good * p.price > q.total ? 'good' : 'bad'}">После распродажи партии ${money(q.good * p.price - q.total)} до расходов офиса</div>
 ${btn('Заказать за ' + money(q.total), 'order', p.id, 'primary')}</section></div>`;
}
function companyView(s) {
  const tab = s.section || 'Команда',
    c = s.contract,
    cap = 2 + s.office * 4;
  let out =
    '<div class="row"><h2>' +
    esc(s.name) +
    '</h2>' +
    ['Команда', 'Офис', 'Продвижение', 'Финансы']
      .map((t) => btn(t, 'section', t, t === tab ? 'primary' : ''))
      .join('') +
    '</div>';
  if (tab === 'Команда')
    return (
      out +
      `<div class="grid"><section class="panel list"><h3>Найм · $600 за человека</h3>${roles.map((r, i) => btn(r + ' · $' + salaries[i] + ' / мес.', 'hire', i)).join('')}</section>
 <section class="panel list"><h3>Штат · ${s.staff.length} / ${cap}</h3>Основатель · без зарплаты
 ${s.staff.map((w, i) => '<div class="row">' + w.name + ' · ' + w.role + ' · опыт ' + Math.floor(w.xp) + '% ' + btn('Уволить', 'fire', i) + '</div>').join('')}
 <small>С опытом растёт эффективность работы по специальности.</small>${btn('Расширить офис', 'section', 'Офис')}</section></div>`
    );
  if (tab === 'Офис')
    return (
      out +
      `<div class="grid"><section class="panel list"><h3>${offices[s.office]}</h3>${cap} мест для сотрудников. Переезд добавит 4 места и $950 расходов в месяц.
 ${s.office < 3 ? btn(offices[s.office + 1] + ' · ' + money(18000 * 3 ** s.office), 'office') : 'Офис полностью оснащён'}</section><section class="panel list"><h3>Оборудование · ${s.equipment}/3</h3>Ускоряет исследования и разработку. Обслуживание стоит $220 в месяц за уровень.
 ${s.equipment < 3 ? btn(['Логический анализатор', 'Зондовая станция', 'Кластер САПР'][s.equipment] + ' · ' + money(5500 * 3 ** s.equipment), 'equip') : 'Все стенды установлены'}</section></div>`
    );
  if (tab === 'Продвижение')
    return (
      out +
      `<div class="grid"><section class="panel list"><h3>Реклама</h3>Интерес покупателей выше на 35% в течение 30 дней.
 ${s.promo > s.day ? 'Осталось ' + (s.promo - s.day) + ' дн.' : btn('Запустить за $2 300', 'promo')}</section><section class="panel list"><h3>Контракт с дистрибьютором</h3>${c ? 'Осталось продать ' + c.left + ' шт. за ' + (c.end - s.day) + ' дн. Премия ' + money(c.reward) + ' / штраф ' + money(c.fine) : 'Продайте указанный объём за 30 дней через обычные каналы. Премия $0,75 за единицу плана, при срыве штраф $0,30.' + [3000, 8000, 20000].map((n) => btn('Подписать на ' + n + ' шт.', 'contract', n)).join('')}</section></div>`
    );
  return (
    out +
    `<section class="panel list"><div class="row"><h3>Кредит · ${money(s.debt)}</h3>1,2% за 30 дней · лимит $100 000 ${s.debt < 100000 ? btn('Взять $25 000', 'borrow') : ''}${s.debt ? btn('Вернуть $25 000', 'repay') : ''}</div>Постоянные расходы ${money(overhead(s))} в день. Банкротство после 30 дней с отрицательным балансом.</section>
 <div class="grid">${[{ flow: s.flow, cash: s.cash }, ...s.book]
   .map(
     (b) =>
       '<section class="panel list"><h3>' +
       (b.day ? 'Период до ' + dateLabel(b.day) : 'Текущие 30 дней') +
       '</h3>' +
       Object.entries(b.flow)
         .map(
           ([k, n]) =>
             '<div class="between">' +
             esc(k) +
             '<b class="' +
             (n >= 0 ? 'good' : 'bad') +
             '">' +
             money(n) +
             '</b></div>',
         )
         .join('') +
       '<b>Баланс ' +
       money(b.cash) +
       '</b></section>',
   )
   .join('')}</div>`
  );
}

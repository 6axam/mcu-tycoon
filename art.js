// Small, hand-drawn enamel badges for the navigation and company emblems.
const glyphs = {
  home: 'M2 12 12 3l10 9h-3v9h-5v-6h-4v6H5v-9Z',
  design:
    'M5 5h14v14H5z M9 9h6v6H9z M8 2v3m4-3v3m4-3v3M8 19v3m4-3v3m4-3v3M2 8h3m-3 4h3m-3 4h3m14-8h3m-3 4h3m-3 4h3',
  factory: 'M2 21V4h4l1 9 7-6v6l8-6v14Z M6 17h2m3 0h2m3 0h2',
  research: 'M8 2h8m-6 0v7L3 20q0 2 2 2h14q2 0 2-2L14 9V2M7 14h10M11 18h1',
  lab: 'M3 3h18v15H3zM9 22h6m-3-4v4M5 11h3l2-5 4 9 2-5h3',
  market: 'M3 3v18h19M6 15l5-6 4 3 6-8m-5 0h5v5',
  shop: 'M2 3h3l3 13h11l3-9H6M9 20h1m7 0h1M13 7V3m-2 2 2-2 2 2',
  forum: 'M2 4h16v12H9l-5 4v-4H2zM6 8h8m-8 4h5m10-4v11h-2v3l-4-3h-4',
  company:
    'M9 12a4.5 4.5 0 1 0 0-9 4.5 4.5 0 1 0 0 9M2 21v-2q0-5 7-5t7 5v2ZM16 4q7 3 1 8m1 2q5 1 4 7h-3',
  star: 'M12 2l3 7 7 1-5 5 1 7-6-4-6 4 1-7-5-5 7-1Z',
  cash: 'M2 5h20v14H2zM12 8a4 4 0 1 0 0 8 4 4 0 1 0 0-8M5 11v2m14-2v2',
  date: 'M3 5h18v16H3zM3 10h18M8 3v4m8-4v4m-9 7h2m3 0h2m3 0h1m-11 3h2m3 0h2',
  bolt: 'M14 2 4 14h7l-1 8 10-13h-7Z',
  mountain: 'M2 20 10 4l4 8 3-5 6 13ZM9 20l5-8',
  orbit: 'M12 2 22 12 12 22 2 12ZM7 12l5-5 5 5-5 5Z',
  wave: 'M2 12h4l3-9 5 18 4-9h4',
  menu: 'M3 5h18M3 12h18M3 19h18',
  back: 'M20 12H3m8-8-8 8 8 8',
  pause: 'M8 5v14m8-14v14',
};
const colors = {
  home: '#ffdb82',
  design: '#55eada',
  factory: '#ffab68',
  research: '#bb96ff',
  lab: '#7fceff',
  market: '#8ee986',
  forum: '#ff94b7',
  shop: '#ffd262',
  company: '#88adff',
  cash: '#7de795',
  date: '#8fceff',
  star: '#ffe071',
  bolt: '#ffcc46',
  mountain: '#57e2c2',
  orbit: '#ff8c69',
  wave: '#86c8ff',
};
function icon(k) {
  return (
    '<svg class="ico" aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="' +
    (colors[k] || 'currentColor') +
    '" stroke-width="' +
    (k === 'pause' ? 4 : 2.1) +
    '" stroke-linecap="round" stroke-linejoin="round"><path d="' +
    glyphs[k] +
    '"/></svg>'
  );
}
const logos = ['bolt', 'mountain', 'orbit', 'wave', 'design'];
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

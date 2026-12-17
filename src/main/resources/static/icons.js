const paths = {
  grid: 'M3 3h7v7H3z M14 3h7v7h-7z M3 14h7v7H3z M14 14h7v7h-7z',
  calendar: 'M4 5h16q1 0 1 1v14H3V6q0-1 1-1z M7 3v4m10-4v4M3 10h18M8 14h2m4 0h2m-8 3h2',
  archive: 'M3 4h18v5H3z M5 9v11h14V9M10 13h4',
  columns: 'M4 3h16q1 0 1 1v16q0 1-1 1H4q-1 0-1-1V4q0-1 1-1zM9 3v18m6-18v18',
  list: 'M3 5h1m4 0h13M3 12h1m4 0h13M3 19h1m4 0h13',
  search: 'M18 10.5a7.5 7.5 0 1 1-15 0 7.5 7.5 0 0 1 15 0ZM16 16l5 5',
  plus: 'M12 5v14M5 12h14', x: 'M6 6l12 12M6 18 18 6',
  external: 'M14 4h6v6M20 4 10 14M10 5H5v14h14v-5',
  pin: 'M20 10c0 5-8 12-8 12S4 15 4 10a8 8 0 1 1 16 0ZM15 10a3 3 0 1 1-6 0 3 3 0 1 1 6 0',
  sort: 'M7 3v18m-4-4 4 4 4-4m6 4V3m-4 4 4-4 4 4',
  arrow: 'M4 12h16m-7-7 7 7-7 7', right: 'M9 6l6 6-6 6',
  info: 'M22 12a10 10 0 1 1-20 0 10 10 0 1 1 20 0ZM12 11v5m0-9v.4',
  clock: 'M22 12a10 10 0 1 1-20 0 10 10 0 1 1 20 0ZM12 6v6l4 2',
  download: 'M12 3v12m-5-5 5 5 5-5M4 15v5h16v-5',
  pencil: 'M4 16 17 3l4 4L8 20l-5 1ZM14 6l4 4'
};

export function icon(name) {
  const svg = document.createElementNS('http://www.w3.org/2000/svg', 'svg');
  const path = document.createElementNS(svg.namespaceURI, 'path');
  svg.setAttribute('viewBox', '0 0 24 24');
  svg.setAttribute('aria-hidden', 'true');
  path.setAttribute('d', paths[name]);
  svg.append(path);
  return svg;
}

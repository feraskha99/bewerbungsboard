import {icon} from './icons.js';
import {request, localDay, localMinute, calendarEvent} from './data.js';

const $ = selector => document.querySelector(selector);
const form = $('#form'), fields = form.elements;
const stages = {SAVED:'Gemerkt', APPLIED:'Beworben', INTERVIEW:'Gespräch', OFFER:'Angebot', CLOSED:'Archiv'};
const pages = {board:'Bewerbungen', dates:'Termine', archive:'Archiv'};
const results = $('#results');
let rows = [], page = 'board', view = 'board', editing, timer;

function el(tag, cls, ...children) {
  const node = document.createElement(tag);
  node.className = cls;
  node.append(...children);
  return node;
}

function button(cls, label, action, ...children) {
  const node = el('button', cls, ...children);
  node.type = 'button';
  node.setAttribute('aria-label', label);
  node.addEventListener('click', action);
  return node;
}

function setText(node, text) {
  node.textContent = text;
  node.hidden = !text;
}

function toast(message) {
  clearTimeout(timer);
  setText($('#toast'), message);
  timer = setTimeout(() => setText($('#toast'), ''), 3300);
}

function when(value) {
  const date = new Date(value), now = new Date();
  const tomorrow = new Date(now);
  tomorrow.setDate(now.getDate() + 1);
  let day = date.toLocaleDateString('de-DE', {day:'2-digit', month:'short', year:date.getFullYear() === now.getFullYear() ? undefined : 'numeric'});
  if (localDay(date) === localDay(now)) day = 'Heute';
  if (localDay(date) === localDay(tomorrow)) day = 'Morgen';
  return day + ', ' + date.toLocaleTimeString('de-DE', {hour:'2-digit', minute:'2-digit'}) + ' Uhr';
}

function upcoming() {
  const dates = rows.filter(r => r.interviewAt).sort((a,b) => Date.parse(a.interviewAt) - Date.parse(b.interviewAt));
  const next = dates.find(r => Date.parse(r.interviewAt) >= Date.now());
  const hero = $('#upcoming');
  hero.hidden = page !== 'board' || !next;
  if (!hero.hidden) {
    hero.replaceChildren(
      el('span', 'overline', icon('calendar'), 'Nächstes Gespräch'),
      el('strong', '', when(next.interviewAt)),
      el('span', 'next-role', next.company, ' · ', next.title, icon('arrow'))
    );
    hero.onclick = () => edit(next);
  }
  return dates;
}

function download(row) {
  const blob = new Blob([calendarEvent(row)], {type:'text/calendar;charset=utf-8'});
  const link = document.createElement('a');
  link.href = URL.createObjectURL(blob);
  link.download = 'jobspur-' + localDay(new Date(row.interviewAt)) + '.ics';
  link.click();
  setTimeout(() => URL.revokeObjectURL(link.href), 5000);
}

function logo(company) {
  const letters = company.split(/\s+/).slice(0, 2).map(s => Array.from(s)[0]).join('').toUpperCase();
  const color = [...company].reduce((n,c) => n + c.codePointAt(0), 0) % 6;
  const node = el('span', 'logo color-' + color, letters);
  node.setAttribute('aria-hidden', 'true');
  return node;
}

function card(row, compact) {
  const role = el('span', 'role', el('b', '', row.company), el('span', 'job', row.title));
  const open = button('entry', row.company + ' – ' + row.title + ' bearbeiten', () => edit(row),
      logo(row.company), role);
  if (row.location) open.append(el('span', 'place', icon('pin'), row.location));
  if (compact) open.append(el('span', 'badge ' + row.stage, stages[row.stage]));
  if (row.interviewAt) {
    open.append(el('span', 'appointment', icon('calendar'), when(row.interviewAt)));
  } else if (row.appliedOn) {
    const day = new Date(row.appliedOn + 'T12:00');
    open.append(el('span', 'applied', icon('clock'), 'Beworben am ' + day.toLocaleDateString('de-DE')));
  }
  open.append(el('span', 'edit', icon(compact ? 'right' : 'pencil')));
  const result = el('article', compact ? 'line' : 'card', open);
  if (page === 'dates') {
    result.append(button('secondary ics', 'Kalenderdatei für ' + row.company + ' herunterladen',
        () => download(row), icon('download'), 'Kalenderdatei'));
  }
  return result;
}

function column(stage, items) {
  const label = stages[stage];
  const add = button('icon', 'Hinzufügen: ' + label, () => edit(null, stage), icon('plus'));
  const header = el('h2', '', el('span', 'dot'), label, el('span', 'count', String(items.length)), add);
  const section = el('section', 'column ' + stage, header, ...items.map(row => card(row, false)));
  if (!items.length) section.append(button('empty-add', label, () => edit(null, stage), icon('plus'), 'Hinzufügen'));
  return section;
}

function render() {
  const dates = upcoming();
  const board = page === 'board';
  $('#views').hidden = !board;
  $('#sort-box').hidden = page === 'dates';
  $('#new').hidden = page === 'archive';
  $('#new').lastChild.textContent = page === 'dates' ? 'Neuer Termin' : 'Neue Bewerbung';
  $('#page-title').textContent = pages[page];
  document.title = pages[page] + ' · Jobspur';
  for (const id of ['board', 'list']) {
    $('#' + id).setAttribute('aria-pressed', String(view === id));
  }
  document.querySelectorAll('nav a').forEach(a => {
    if (a.hash === '#' + page) a.setAttribute('aria-current', 'page');
    else a.removeAttribute('aria-current');
  });
  const query = $('#query').value.trim().toLocaleLowerCase('de');
  const source = page === 'dates' ? dates : rows.filter(r => (r.stage !== 'CLOSED') === board);
  const shown = source.filter(r => [r.company, r.title, r.location].join(' ').toLocaleLowerCase('de').includes(query));
  if (page !== 'dates') {
    if ($('#sort').value === 'company') shown.sort((a,b) => a.company.localeCompare(b.company, 'de'));
    if ($('#sort').value === 'applied') shown.sort((a,b) => (b.appliedOn || '').localeCompare(a.appliedOn || ''));
  }
  results.replaceChildren();
  if (!shown.length) {
    const message = query ? 'Keine Treffer für diese Suche.' : {
      board:'Noch keine Bewerbungen', dates:'Noch keine Gespräche geplant', archive:'Das Archiv ist leer'
    }[page];
    const empty = el('div', 'empty', icon(board ? 'columns' : page === 'archive' ? 'archive' : 'calendar'), el('h2', '', message));
    if (query) empty.append(button('secondary', 'Suche löschen', () => { $('#query').value = ''; render(); }, 'Suche löschen'));
    else if (page !== 'archive') empty.append(button('secondary', 'Anlegen', () => $('#new').click(),
      icon('plus'), board ? 'Erste Bewerbung anlegen' : 'Gespräch eintragen'));
    else empty.append(el('p', '', 'Wähle bei einer Bewerbung den Status „Archiv“, um sie hier abzulegen.'));
    results.append(empty);
  } else if (page === 'dates') {
    const past = shown.filter(r => Date.parse(r.interviewAt) < Date.now());
    const future = shown.slice(past.length);
    for (const [label, group] of [['Bevorstehend', future], ['Vergangen', past.reverse()]]) {
      if (group.length) results.append(el('h2', 'group', label), ...group.map(r => card(r, true)));
    }
  } else if (board && view === 'board') {
    const columns = Object.keys(stages).filter(s => s !== 'CLOSED').map(s => column(s, shown.filter(r => r.stage === s)));
    results.append(el('div', 'board', ...columns));
  } else {
    results.append(...shown.map(r => card(r, true)));
  }
}

function syncForm() {
  const stage = fields.stage.value;
  const interview = stage === 'INTERVIEW';
  $('#timing').hidden = stage === 'SAVED';
  $('#interview-label').hidden = !interview;
  fields.interviewAt.required = interview;
  fields.appliedOn.required = !['SAVED','CLOSED'].includes(stage);
  if (fields.appliedOn.required && !fields.appliedOn.value) fields.appliedOn.value = localDay(new Date());
  const url = fields.url.value.trim();
  const link = $('#open-url');
  link.hidden = !/^https?:\/\//i.test(url) || !fields.url.validity.valid;
  link.href = link.hidden ? '' : url;
}

function edit(row, initial = 'SAVED') {
  editing = row;
  $('#editor-title').textContent = row ? 'Bewerbung bearbeiten' : 'Neue Bewerbung';
  $('#remove').hidden = !row;
  form.reset();
  for (const key of ['company', 'title', 'location', 'appliedOn', 'url', 'notes']) {
    fields[key].value = row?.[key] || '';
  }
  fields.stage.value = row?.stage || initial;
  fields.interviewAt.value = row?.interviewAt ? localMinute(new Date(row.interviewAt)) : '';
  setText($('#problem'), '');
  syncForm();
  $('#editor').showModal();
}

async function reload() {
  rows = await request('applications');
  render();
}

async function change(method, body) {
  const path = editing ? 'applications/' + editing.id + '?version=' + editing.version : 'applications';
  const save = form.querySelector('[type=submit]');
  save.disabled = $('#remove').disabled = true;
  try {
    await request(path, method, body);
    $('#editor').close();
    toast(method === 'DELETE' ? 'Bewerbung gelöscht' : 'Bewerbung gespeichert');
  } catch (error) {
    setText($('#problem'), error.message);
  } finally {
    save.disabled = $('#remove').disabled = false;
  }
  try { await reload(); }
  catch { setText($('#notice'), 'Verbindung unterbrochen. Bitte Seite neu laden.'); }
}

form.onsubmit = event => {
  event.preventDefault();
  const data = Object.fromEntries(new FormData(form));
  data.appliedOn = data.stage === 'SAVED' ? null : data.appliedOn || null;
  data.interviewAt = data.stage === 'INTERVIEW' ? new Date(data.interviewAt).toISOString() : null;
  change(editing ? 'PUT' : 'POST', data);
};

document.querySelectorAll('[data-icon]').forEach(node => node.replaceWith(icon(node.dataset.icon)));
document.querySelectorAll('[data-close]').forEach(node => node.onclick = () => node.closest('dialog').close());
Object.entries(stages).forEach(([value, label]) => fields.stage.add(new Option(label, value)));
fields.stage.onchange = fields.url.oninput = syncForm;
$('#remove').onclick = () => {
  $('#confirm-text').textContent = editing.company + ' – ' + editing.title + ' wird dauerhaft entfernt.';
  $('#confirm').showModal();
};
$('#delete').onclick = () => { $('#confirm').close(); change('DELETE'); };
$('#mode').onclick = () => $('#mode-dialog').showModal();
$('#new').onclick = () => edit(null, page === 'dates' ? 'INTERVIEW' : 'SAVED');
$('#query').oninput = $('#sort').onchange = render;
for (const id of ['board', 'list']) {
  $('#' + id).onclick = () => { view = id; render(); };
}
function navigate() {
  const route = location.hash.slice(1);
  page = Object.hasOwn(pages, route) ? route : 'board';
  $('#query').value = '';
  render();
}
try {
  const config = await request('config');
  $('#mode').append(config.demo ? 'Demomodus' : 'Lokal', icon('info'));
  $('#mode').hidden = false;
  $('#mode-text').textContent = config.demo
    ? 'Die Unternehmen sind erfunden. Änderungen gehen beim Neustart des Servers verloren.'
    : 'Deine Bewerbungen bleiben auf diesem Computer gespeichert. Es gibt keine Synchronisierung mit einem Cloud-Konto.';
  await reload();
  $('#new').disabled = false;
  window.onhashchange = navigate;
  navigate();
  setInterval(() => {
    if (!document.querySelector('dialog[open]') && !results.contains(document.activeElement)) render();
  }, 60000);
} catch {
  results.replaceChildren();
  setText($('#notice'), 'Jobspur ist nicht erreichbar. Starte den Server und lade die Seite neu.');
}

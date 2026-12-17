export async function request(path, method = 'GET', body) {
  const response = await fetch('/api/' + path, {
    method,
    headers: body ? {'Content-Type': 'application/json'} : {},
    body: body && JSON.stringify(body),
    cache: 'no-store'
  });
  if (response.status === 204) return;
  const data = await response.json().catch(() => null);
  if (!response.ok) throw new Error(data?.detail || 'Aktion fehlgeschlagen. Bitte die Eingaben prüfen.');
  return data;
}

const pad = value => String(value).padStart(2, '0');

export function localDay(date) {
  return [date.getFullYear(), pad(date.getMonth() + 1), pad(date.getDate())].join('-');
}

export function localMinute(date) {
  return localDay(date) + 'T' + pad(date.getHours()) + ':' + pad(date.getMinutes());
}

// RFC 5545 folds content lines at 75 octets, not 75 JavaScript characters.
function fold(line) {
  const encoder = new TextEncoder();
  let result = '', width = 0;
  for (const char of line) {
    const bytes = encoder.encode(char).length;
    if (width + bytes > 75) {
      result += '\r\n ';
      width = 1;
    }
    result += char;
    width += bytes;
  }
  return result;
}

export function calendarEvent(row) {
  const stamp = date => date.toISOString().replace(/[-:]/g, '').slice(0, 15) + 'Z';
  const escape = text => text.replace(/([\\;,])/g, '\\$1').replace(/\r\n?|\n/g, '\\n');
  return [
    'BEGIN:VCALENDAR', 'VERSION:2.0', 'PRODID:-//Jobspur//Bewerbungsboard//DE',
    'BEGIN:VEVENT', 'UID:' + row.id + '@jobspur.local', 'SEQUENCE:' + row.version,
    'DTSTAMP:' + stamp(new Date()), 'DTSTART:' + stamp(new Date(row.interviewAt)),
    'SUMMARY:' + escape('Gespräch: ' + row.company + ' – ' + row.title),
    'END:VEVENT', 'END:VCALENDAR', ''
  ].map(fold).join('\r\n');
}

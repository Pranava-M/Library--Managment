/* ==========================================================================
   Athenaeum — browser front end
   A small single-page application. It holds no business logic of its own:
   every rule is enforced by the Java services behind /api.
   ========================================================================== */

const State = { session: null, page: 'dashboard', catalogue: { page: 1, q: '' } };

/* ------------------------------------------------------------------ helpers */

const $ = (sel) => document.querySelector(sel);
const el = (html) => { const t = document.createElement('template'); t.innerHTML = html.trim(); return t.content.firstElementChild; };
const esc = (s) => String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const icon = (name, cls = 'ic') => `<svg viewBox="0 0 24 24" class="${cls}"><use href="#i-${name}"></use></svg>`;
const can = (permission) => State.session?.permissions?.includes(permission);

async function api(path, options = {}) {
  const res = await fetch('/api' + path, {
    method: options.body ? 'POST' : 'GET',
    headers: options.body ? { 'Content-Type': 'application/json' } : {},
    body: options.body ? JSON.stringify(options.body) : undefined
  });
  const data = await res.json().catch(() => ({}));
  if (res.status === 401 && State.session) { signedOut(); throw new Error('Session expired'); }
  if (!res.ok) throw new Error(data.error || 'Request failed');
  return data;
}

function toast(message, kind = 'success') {
  const node = el(`<div class="toast toast-${kind}">${icon(kind === 'error' ? 'alert' : 'check')}<span>${esc(message)}</span></div>`);
  $('#toasts').append(node);
  setTimeout(() => { node.style.opacity = '0'; node.style.transition = 'opacity .3s'; }, 2800);
  setTimeout(() => node.remove(), 3200);
}

/** Wraps an action so every API error surfaces as a toast instead of a blank screen. */
async function run(fn, successMessage) {
  try {
    const result = await fn();
    if (result?.message) toast(result.message);
    else if (successMessage) toast(successMessage);
    return result;
  } catch (e) {
    toast(e.message, 'error');
    return null;
  }
}

function pillClass(status) {
  return {
    'Available': 'pill-success', 'Active': 'pill-success', 'Ready for pickup': 'pill-success',
    'All issued': 'pill-danger', 'Overdue': 'pill-danger', 'Locked': 'pill-danger', 'Lost': 'pill-danger',
    'Last copy': 'pill-warning', 'Expired': 'pill-warning', 'Waiting': 'pill-warning', 'Damaged': 'pill-warning',
    'Reference': 'pill-violet', 'Fulfilled': 'pill-primary'
  }[status] || 'pill-muted';
}

const pill = (text) => `<span class="pill ${pillClass(text)}">${esc(text)}</span>`;

/* -------------------------------------------------------------------- login */

$('#loginBtn').addEventListener('click', signIn);
$('#loginPassword').addEventListener('keydown', e => { if (e.key === 'Enter') signIn(); });
$('#loginEmail').addEventListener('keydown', e => { if (e.key === 'Enter') $('#loginPassword').focus(); });
document.querySelectorAll('.demo-row').forEach(b => b.addEventListener('click', () => {
  $('#loginEmail').value = b.dataset.email;
  $('#loginPassword').value = 'library123';
  signIn();
}));

async function signIn() {
  $('#loginError').textContent = '';
  try {
    State.session = await api('/login', {
      body: { email: $('#loginEmail').value.trim(), password: $('#loginPassword').value }
    });
    startApp();
  } catch (e) {
    $('#loginError').textContent = e.message;
    $('#loginPassword').value = '';
  }
}

function signedOut() {
  State.session = null;
  $('#app').classList.add('hidden');
  $('#login').classList.remove('hidden');
  $('#loginPassword').value = '';
}

$('#logoutBtn').addEventListener('click', async () => {
  await api('/logout');
  signedOut();
});

/* --------------------------------------------------------------- app shell */

const PAGES = [
  { id: 'dashboard',    label: 'Dashboard',    icon: 'dashboard', permission: null },
  { id: 'catalogue',    label: 'Catalogue',    icon: 'book',      permission: 'VIEW_CATALOGUE' },
  { id: 'members',      label: 'Members',      icon: 'users',     permission: 'VIEW_MEMBERS' },
  { id: 'circulation',  label: 'Circulation',  icon: 'swap',      permission: 'ISSUE_LOAN' },
  { id: 'reservations', label: 'Reservations', icon: 'bookmark',  permission: 'PLACE_RESERVATION' },
  { id: 'fines',        label: 'Fines',        icon: 'rupee',     permission: 'VIEW_CATALOGUE' },
  { id: 'reports',      label: 'Reports',      icon: 'chart',     permission: 'VIEW_REPORTS' },
  { id: 'settings',     label: 'Settings',     icon: 'gear',      permission: null }
];

function startApp() {
  $('#login').classList.add('hidden');
  $('#app').classList.remove('hidden');

  $('#userName').textContent = State.session.name;
  $('#userRole').textContent = State.session.role;
  $('#avatar').textContent = State.session.initials;
  $('#sidebarRole').textContent = 'v2.0 · ' + State.session.role;

  const nav = $('#nav');
  nav.innerHTML = '';
  PAGES.filter(p => !p.permission || can(p.permission)).forEach(p => {
    const item = el(`<button class="nav-item" data-page="${p.id}">${icon(p.icon)}<span>${p.label}</span></button>`);
    item.addEventListener('click', () => show(p.id));
    nav.append(item);
  });

  refreshBell();
  setInterval(refreshBell, 60000);
  show('dashboard');
}

async function show(id) {
  State.page = id;
  document.querySelectorAll('.nav-item').forEach(n => n.classList.toggle('active', n.dataset.page === id));
  const page = PAGES.find(p => p.id === id);
  $('#pageTitle').textContent = page.label;
  $('#page').innerHTML = '<div class="empty">Loading…</div>';
  try {
    await RENDER[id]();
  } catch (e) {
    $('#page').innerHTML = `<div class="card empty">${icon('alert')}<h4>Could not load this page</h4><p>${esc(e.message)}</p></div>`;
  }
  refreshBell();
}

$('#globalSearch').addEventListener('keydown', e => {
  if (e.key !== 'Enter') return;
  State.catalogue.q = e.target.value;
  State.catalogue.page = 1;
  e.target.value = '';
  show('catalogue');
});

$('#themeBtn').addEventListener('click', () => {
  const dark = document.body.classList.toggle('dark');
  localStorage.setItem('athenaeum-theme', dark ? 'dark' : 'light');
  $('#themeBtn').innerHTML = icon(dark ? 'sun' : 'moon');
  show(State.page);
});
if (localStorage.getItem('athenaeum-theme') === 'dark') {
  document.body.classList.add('dark');
  $('#themeBtn').innerHTML = icon('sun');
}

document.addEventListener('keydown', e => {
  if (!State.session || !(e.ctrlKey || e.metaKey)) return;
  const index = parseInt(e.key, 10);
  const visible = PAGES.filter(p => !p.permission || can(p.permission));
  if (index >= 1 && index <= visible.length) { e.preventDefault(); show(visible[index - 1].id); }
  if (e.key.toLowerCase() === 'r') { e.preventDefault(); show(State.page); }
});

/* ------------------------------------------------------------ notifications */

async function refreshBell() {
  if (!State.session) return;
  try {
    const data = await api('/notifications');
    const badge = $('#bellBadge');
    badge.textContent = data.unread > 9 ? '9+' : data.unread;
    badge.classList.toggle('hidden', data.unread === 0);
    State.notifications = data.items;
  } catch { /* the bell is not important enough to interrupt the user */ }
}

$('#bell').addEventListener('click', () => {
  const panel = $('#notifyPanel');
  if (!panel.classList.contains('hidden')) { panel.classList.add('hidden'); return; }
  const items = State.notifications || [];
  const tone = { OVERDUE: 'alert', DUE_SOON: 'clock', RESERVATION_READY: 'bookmark', FINE: 'rupee' };
  panel.innerHTML = items.length === 0
    ? '<div class="empty">Nothing to show</div>'
    : items.map(n => `<div class="notify-item ${n.read ? '' : 'unread'}">${icon(tone[n.type] || 'bell')}
        <div><strong>${esc(n.title)}</strong><p>${esc(n.message)}</p><p>${esc(n.at)}</p></div></div>`).join('')
      + '<div style="padding:8px"><button class="btn btn-secondary btn-sm btn-block" id="markRead">Mark all as read</button></div>';
  panel.classList.remove('hidden');
  const mark = $('#markRead');
  if (mark) mark.addEventListener('click', async () => {
    await api('/notifications/read', { body: {} });
    panel.classList.add('hidden');
    refreshBell();
  });
});
document.addEventListener('click', e => {
  if (!e.target.closest('#bell') && !e.target.closest('#notifyPanel')) $('#notifyPanel').classList.add('hidden');
});

/* -------------------------------------------------------------------- modal */

function modal(title, subtitle, bodyHtml, actions) {
  const backdrop = el(`<div class="modal-backdrop"><div class="modal">
      <h3>${esc(title)}</h3><p class="sub">${esc(subtitle)}</p>
      <div class="modal-body">${bodyHtml}</div>
      <p class="error" id="modalError"></p>
      <div class="modal-actions"></div></div></div>`);
  const actionBar = backdrop.querySelector('.modal-actions');
  actions.forEach(a => {
    const button = el(`<button class="btn ${a.style || 'btn-secondary'}">${esc(a.label)}</button>`);
    button.addEventListener('click', () => a.onClick(backdrop, close));
    actionBar.append(button);
  });
  backdrop.addEventListener('click', e => { if (e.target === backdrop) close(); });
  function close() { backdrop.remove(); }
  $('#modalHost').append(backdrop);
  return { close, error: (m) => backdrop.querySelector('#modalError').textContent = m };
}

const value = (root, name) => root.querySelector(`[name=${name}]`).value.trim();
const checked = (root, name) => root.querySelector(`[name=${name}]`).checked;

/* ------------------------------------------------------------------ charts */

const SERIES = ['#4F46E5', '#0EA5E9', '#14B8A6', '#F59E0B', '#8B5CF6', '#16A34A', '#EC4899', '#64748B'];
const niceCeiling = (v) => { const m = Math.pow(10, Math.floor(Math.log10(Math.max(1, v)))); return Math.ceil(v / m) * m; };
const trimNum = (v) => (v === Math.round(v) ? v : v.toFixed(1));

/** Line chart, optionally with a second comparison series. */
function lineChart(series, compare, names = []) {
  const W = 560, H = 220, L = 40, R = 14, T = 16, B = 30;
  const w = W - L - R, h = H - T - B;
  const peak = niceCeiling(Math.max(1, ...series.map(d => d.value), ...(compare || []).map(d => d.value)));
  const x = i => L + (series.length === 1 ? w / 2 : (w * i) / (series.length - 1));
  const y = v => T + h - (h * v) / peak;

  let svg = `<svg class="chart" viewBox="0 0 ${W} ${H}" preserveAspectRatio="xMidYMid meet">`;
  for (let i = 0; i <= 4; i++) {
    const gy = T + h - (h * i) / 4;
    svg += `<line class="grid-line" x1="${L}" y1="${gy}" x2="${L + w}" y2="${gy}"/>`;
    svg += `<text class="axis-label" x="${L - 6}" y="${gy + 4}" text-anchor="end">${trimNum((peak * i) / 4)}</text>`;
  }
  const draw = (data, color, fill) => {
    if (!data?.length) return '';
    const points = data.map((d, i) => `${x(i)},${y(d.value)}`).join(' ');
    let out = '';
    if (fill) out += `<polygon points="${L},${T + h} ${points} ${L + w},${T + h}" fill="${color}" opacity="0.12"/>`;
    out += `<polyline points="${points}" fill="none" stroke="${color}" stroke-width="2.4"
             stroke-linecap="round" stroke-linejoin="round"/>`;
    out += data.map((d, i) => `<circle cx="${x(i)}" cy="${y(d.value)}" r="3.5" fill="var(--surface)"
             stroke="${color}" stroke-width="2"><title>${esc(d.label)}: ${d.value}</title></circle>`).join('');
    return out;
  };
  svg += draw(series, SERIES[0], true);
  svg += draw(compare, SERIES[1], false);
  svg += series.map((d, i) => {
    const anchor = i === 0 ? 'start' : i === series.length - 1 ? 'end' : 'middle';
    return `<text x="${x(i)}" y="${H - 10}" text-anchor="${anchor}">${esc(d.label)}</text>`;
  }).join('');
  if (compare?.length && names.length === 2) {
    svg += `<rect x="${L}" y="2" width="9" height="9" rx="3" fill="${SERIES[0]}"/><text x="${L + 14}" y="10">${esc(names[0])}</text>`;
    svg += `<rect x="${L + 70}" y="2" width="9" height="9" rx="3" fill="${SERIES[1]}"/><text x="${L + 84}" y="10">${esc(names[1])}</text>`;
  }
  return svg + '</svg>';
}

/** Vertical bars, used for the loan-outcome breakdown. */
function barChart(series) {
  const W = 480, H = 220, L = 40, R = 12, T = 14, B = 30;
  const w = W - L - R, h = H - T - B;
  const peak = niceCeiling(Math.max(1, ...series.map(d => d.value)));
  const slot = w / Math.max(1, series.length);
  const width = Math.min(slot * 0.5, 40);

  let svg = `<svg class="chart" viewBox="0 0 ${W} ${H}" preserveAspectRatio="xMidYMid meet">`;
  for (let i = 0; i <= 4; i++) {
    const gy = T + h - (h * i) / 4;
    svg += `<line class="grid-line" x1="${L}" y1="${gy}" x2="${L + w}" y2="${gy}"/>`;
    svg += `<text class="axis-label" x="${L - 6}" y="${gy + 4}" text-anchor="end">${trimNum((peak * i) / 4)}</text>`;
  }
  series.forEach((d, i) => {
    const cx = L + slot * (i + 0.5);
    const bh = Math.max(2, (h * d.value) / peak);
    svg += `<rect x="${cx - width / 2}" y="${T + h - bh}" width="${width}" height="${bh}" rx="5"
             fill="${SERIES[i % SERIES.length]}"><title>${esc(d.label)}: ${d.value}</title></rect>`;
    svg += `<text x="${cx}" y="${H - 10}" text-anchor="middle">${esc(d.label)}</text>`;
  });
  return svg + '</svg>';
}

/** Horizontal bars, best when the labels are long (book and member names). */
function hbarChart(series, suffix = '') {
  const rowHeight = 30, W = 460, H = Math.max(90, series.length * rowHeight + 10);
  const labelWidth = 165, trackX = labelWidth + 8, trackW = W - trackX - 44;
  const peak = Math.max(1, ...series.map(d => d.value));

  let svg = `<svg class="chart" viewBox="0 0 ${W} ${H}" preserveAspectRatio="xMidYMid meet" style="height:${H}px">`;
  series.forEach((d, i) => {
    const y = i * rowHeight + 8, bh = 18;
    const label = d.label.length > 26 ? d.label.slice(0, 25) + '…' : d.label;
    svg += `<text x="0" y="${y + 13}">${esc(label)}</text>`;
    svg += `<rect x="${trackX}" y="${y}" width="${trackW}" height="${bh}" rx="9" fill="var(--surface-alt)"/>`;
    svg += `<rect x="${trackX}" y="${y}" width="${Math.max(4, (trackW * d.value) / peak)}" height="${bh}" rx="9"
             fill="${SERIES[i % SERIES.length]}"><title>${esc(d.label)}: ${d.value}</title></rect>`;
    svg += `<text x="${trackX + trackW + 6}" y="${y + 13}">${trimNum(d.value)}${esc(suffix)}</text>`;
  });
  return svg + '</svg>';
}

/** Donut with a legend, used for genre and member-category splits. */
function donutChart(series) {
  const total = series.reduce((sum, d) => sum + d.value, 0);
  if (!total) return '<div class="empty">No data yet</div>';
  const W = 420, H = 220, size = 170, cx = 95, cy = H / 2, r = size / 2, inner = r * 0.58;
  let angle = -90;

  let svg = `<svg class="chart" viewBox="0 0 ${W} ${H}" preserveAspectRatio="xMidYMid meet">`;
  series.forEach((d, i) => {
    const sweep = (360 * d.value) / total;
    const end = angle + sweep;
    const pt = (a, radius) => [cx + radius * Math.cos(a * Math.PI / 180), cy + radius * Math.sin(a * Math.PI / 180)];
    const [x1, y1] = pt(angle, r), [x2, y2] = pt(end, r);
    const [x3, y3] = pt(end, inner), [x4, y4] = pt(angle, inner);
    const large = sweep > 180 ? 1 : 0;
    svg += `<path d="M${x1} ${y1} A${r} ${r} 0 ${large} 1 ${x2} ${y2} L${x3} ${y3} A${inner} ${inner} 0 ${large} 0 ${x4} ${y4} Z"
             fill="${SERIES[i % SERIES.length]}"><title>${esc(d.label)}: ${d.value}</title></path>`;
    angle = end;
  });
  svg += `<text class="donut-total" x="${cx}" y="${cy + 2}" text-anchor="middle">${trimNum(total)}</text>`;
  svg += `<text x="${cx}" y="${cy + 17}" text-anchor="middle">total</text>`;

  let ly = Math.max(16, cy - series.length * 10);
  series.forEach((d, i) => {
    const label = d.label.length > 18 ? d.label.slice(0, 17) + '…' : d.label;
    svg += `<rect x="200" y="${ly - 8}" width="9" height="9" rx="3" fill="${SERIES[i % SERIES.length]}"/>`;
    svg += `<text class="donut-legend" x="216" y="${ly}" style="fill:var(--text)">${esc(label)}</text>`;
    svg += `<text class="donut-legend" x="${W - 12}" y="${ly}" text-anchor="end">${trimNum(d.value)}</text>`;
    ly += 20;
  });
  return svg + '</svg>';
}

const statCard = (caption, value, note, tone, iconName) => `
  <div class="card stat">
    <div class="stat-head">
      <div class="stat-caption">${esc(caption.toUpperCase())}</div>
      <div class="tile" style="background:${tone}22;color:${tone}">${icon(iconName)}</div>
    </div>
    <div class="stat-value">${esc(value)}</div>
    <div class="stat-note">${esc(note)}</div>
  </div>`;

const card = (heading, body, action = '') =>
  `<section class="card"><div class="card-head"><h3>${esc(heading)}</h3>${action}</div>${body}</section>`;

const emptyState = (heading, detail) =>
  `<div class="empty">${icon('check')}<h4>${esc(heading)}</h4><p>${esc(detail)}</p></div>`;

function table(columns, rows) {
  if (!rows.length) return `<div class="empty"><h4>Nothing to show</h4><p>No records match the current filters.</p></div>`;
  return `<div class="table-wrap"><table><thead><tr>${columns.map(c =>
      `<th${c.num ? ' class="num"' : ''}>${esc(c.label)}</th>`).join('')}</tr></thead>
    <tbody>${rows.map(r => `<tr${r._id ? ` data-id="${esc(r._id)}" class="clickable"` : ''}>${columns.map(c =>
      `<td${c.num ? ' class="num"' : ''}>${c.raw ? r[c.key] : esc(r[c.key])}</td>`).join('')}</tr>`).join('')}</tbody></table></div>`;
}

/* --------------------------------------------------------------- selection */

let selectedRow = null;
function enableSelection(scope = document) {
  selectedRow = null;
  scope.querySelectorAll('tbody tr.clickable').forEach(tr => {
    tr.addEventListener('click', () => {
      scope.querySelectorAll('tbody tr').forEach(o => o.classList.remove('selected'));
      tr.classList.add('selected');
      selectedRow = tr.dataset.id;
    });
  });
}
function requireSelection(message) {
  if (!selectedRow) { toast(message, 'info'); return null; }
  return selectedRow;
}

/* ================================================================== PAGES */

const RENDER = {};

/* ---------------------------------------------------------------- dashboard */

RENDER.dashboard = async () => {
  const d = await api('/dashboard');
  const k = d.kpis;
  $('#pageSubtitle').textContent = 'Overview for ' + d.today;

  const overdueBody = d.overdue.length === 0
    ? emptyState('Nothing is overdue', 'Every book is either on the shelf or within its due date.')
    : table([
        { key: 'id', label: 'Loan' }, { key: 'title', label: 'Title' }, { key: 'member', label: 'Member' },
        { key: 'due', label: 'Due' }, { key: 'daysLate', label: 'Days late', num: true },
        { key: 'fine', label: 'Fine', num: true }
      ], d.overdue);

  $('#page').innerHTML = `
    <div class="grid grid-5">
      ${statCard('Titles in catalogue', k.titles, `${k.totalCopies} copies · ${k.availableCopies} on shelf`, '#4F46E5', 'book')}
      ${statCard('Active members', k.activeMembers, `${k.members} registered in total`, '#14B8A6', 'users')}
      ${statCard('Books on loan', k.openLoans, `${k.utilisation}% of stock in circulation`, '#0EA5E9', 'swap')}
      ${statCard('Overdue', k.overdueLoans, k.overdueLoans === 0 ? 'Nothing outstanding' : 'Needs follow-up today', '#DC2626', 'alert')}
      ${statCard('Fines outstanding', k.outstandingFines, `${k.collectedThisMonth} collected this month`, '#F59E0B', 'rupee')}
    </div>
    <div class="grid grid-60-40">
      ${card('Circulation over the last six months', lineChart(d.issued, d.returned, ['Issued', 'Returned']))}
      ${card('Collection by genre', donutChart(d.genres))}
    </div>
    <div class="grid grid-60-40">
      ${card(`Overdue loans (${d.overdue.length})`, overdueBody)}
      <div class="grid">
        ${card('Most borrowed', hbarChart(d.topBooks))}
        ${card('Recent activity', d.activity.map(a => `<div class="activity">${icon('clock')}
            <div><strong>${esc(a.action)} · ${esc(a.entity)}</strong><span>${esc(a.detail)}</span></div>
            <time>${esc(a.at)}</time></div>`).join(''))}
      </div>
    </div>`;
};

/* ---------------------------------------------------------------- catalogue */

RENDER.catalogue = async () => {
  $('#pageSubtitle').textContent = 'Search, filter and maintain the collection';
  const lookups = await api('/lookups');
  const c = State.catalogue;

  const controls = `
    <div class="toolbar">
      <div class="search-wrap"><svg viewBox="0 0 24 24" class="ic"><use href="#i-search"></use></svg>
        <input id="bookSearch" type="search" placeholder="Title, author, ISBN, publisher or tag" value="${esc(c.q)}"></div>
      <select id="genreFilter"><option value="">All genres</option>
        ${lookups.genres.map(g => `<option value="${g.id}">${esc(g.name)}</option>`).join('')}</select>
      <select id="sortFilter">
        <option value="relevance">Relevance</option><option value="title">Title A–Z</option>
        <option value="newest">Newest</option><option value="popular">Most borrowed</option>
        <option value="available">Most available</option></select>
      <label><input type="checkbox" id="availableFilter"> Available only</label>
      <div class="spacer"></div>
      ${can('MANAGE_BOOKS') ? `<button class="btn btn-primary btn-sm" id="addBook">${icon('plus')} Add book</button>
        <button class="btn btn-secondary btn-sm" id="editBook">${icon('edit')} Edit</button>
        <button class="btn btn-danger btn-sm" id="deleteBook">${icon('trash')} Remove</button>` : ''}
      <button class="btn btn-secondary btn-sm" id="detailBook">${icon('book')} Details</button>
    </div>`;

  $('#page').innerHTML = card('Catalogue', `<div id="bookResults"></div>`, '').replace('<h3>Catalogue</h3>', '') ;
  $('#page').innerHTML = `<section class="card">${controls}<div id="bookResults" style="margin-top:14px"></div></section>`;

  const load = async () => {
    const params = new URLSearchParams({
      q: c.q, genre: $('#genreFilter').value, sort: $('#sortFilter').value,
      available: $('#availableFilter').checked, page: c.page, size: 12
    });
    const data = await api('/books?' + params);
    $('#bookResults').innerHTML = table([
      { key: 'isbn', label: 'ISBN' }, { key: 'title', label: 'Title' }, { key: 'author', label: 'Author' },
      { key: 'genre', label: 'Genre' }, { key: 'year', label: 'Year' }, { key: 'shelf', label: 'Shelf' },
      { key: 'copies', label: 'Copies', num: true }, { key: 'statusPill', label: 'Status', raw: true }
    ], data.items.map(b => ({ ...b, _id: b.isbn, copies: `${b.available} / ${b.total}`, statusPill: pill(b.status) })))
      + `<div class="pager"><span>${data.totalItems === 0 ? 'No titles match the current filters'
          : `Showing ${data.from}–${data.to} of ${data.totalItems} · page ${data.page} of ${data.totalPages}`}</span>
         <span><button class="btn btn-secondary btn-sm" id="prevPage" ${data.page <= 1 ? 'disabled' : ''}>Previous</button>
         <button class="btn btn-secondary btn-sm" id="nextPage" ${data.page >= data.totalPages ? 'disabled' : ''}>Next</button></span></div>`;
    enableSelection($('#bookResults'));
    $('#bookResults').querySelectorAll('tbody tr').forEach(tr =>
      tr.addEventListener('dblclick', () => openBookDetail(tr.dataset.id)));
    $('#prevPage').addEventListener('click', () => { c.page--; load(); });
    $('#nextPage').addEventListener('click', () => { c.page++; load(); });
  };

  let timer;
  $('#bookSearch').addEventListener('input', e => {
    clearTimeout(timer);
    timer = setTimeout(() => { c.q = e.target.value; c.page = 1; load(); }, 220);
  });
  ['genreFilter', 'sortFilter', 'availableFilter'].forEach(id =>
    $('#' + id).addEventListener('change', () => { c.page = 1; load(); }));

  if (can('MANAGE_BOOKS')) {
    $('#addBook').addEventListener('click', () => bookForm(null, lookups, load));
    $('#editBook').addEventListener('click', async () => {
      const isbn = requireSelection('Select a title first');
      if (isbn) bookForm(await api('/books/detail?isbn=' + isbn), lookups, load);
    });
    $('#deleteBook').addEventListener('click', async () => {
      const isbn = requireSelection('Select a title first');
      if (!isbn) return;
      if (!confirm('Remove this title from the catalogue?')) return;
      await run(() => api('/books/delete', { body: { isbn } }));
      load();
    });
  }
  $('#detailBook').addEventListener('click', () => {
    const isbn = requireSelection('Select a title first');
    if (isbn) openBookDetail(isbn);
  });

  await load();
};

function bookForm(book, lookups, reload) {
  const isEdit = !!book;
  const body = `
    <div class="grid grid-2">
      <label class="field"><span>ISBN (10 or 13 digits)</span>
        <input name="isbn" value="${esc(book?.isbn || '')}" ${isEdit ? 'readonly' : ''}></label>
      <label class="field"><span>TITLE</span><input name="title" value="${esc(book?.title || '')}"></label>
      <label class="field"><span>AUTHOR</span><select name="authorId">
        ${lookups.authors.map(a => `<option value="${a.id}">${esc(a.name)}</option>`).join('')}</select></label>
      <label class="field"><span>GENRE</span><select name="genreId">
        ${lookups.genres.map(g => `<option value="${g.id}">${esc(g.name)}</option>`).join('')}</select></label>
      <label class="field"><span>PUBLISHER</span><input name="publisher" value="${esc(book?.publisher === '-' ? '' : book?.publisher || '')}"></label>
      <label class="field"><span>PUBLICATION YEAR</span><input name="year" type="number" value="${esc(book?.year === '-' ? '' : book?.year || '')}"></label>
      <label class="field"><span>TOTAL COPIES</span><input name="copies" type="number" min="1" value="${book?.total || 1}"></label>
      <label class="field"><span>PAGES</span><input name="pages" type="number" value="${book?.pages || 0}"></label>
      <label class="field"><span>PRICE (caps the fine)</span><input name="price" type="number" step="0.01" value="${(book?.price || '').toString().replace(/[^\d.]/g, '') || 0}"></label>
      <label class="field"><span>LANGUAGE</span><input name="language" value="${esc(book?.language || 'English')}"></label>
      <label class="field"><span>SHELF LOCATION</span><input name="shelf" value="${esc(book?.shelf === '-' ? '' : book?.shelf || '')}"></label>
      <label class="field" style="display:flex;align-items:center;gap:8px;margin-top:22px">
        <input type="checkbox" name="referenceOnly" style="width:auto" ${book?.status === 'Reference' ? 'checked' : ''}>
        <span style="margin:0">Reference only (cannot be borrowed)</span></label>
    </div>
    <label class="field"><span>DESCRIPTION</span><textarea name="description">${esc(book?.description || '')}</textarea></label>`;

  const m = modal(isEdit ? 'Edit book' : 'Add a book',
    isEdit ? book.title : 'Catalogue a new title', body, [
      { label: 'Cancel', onClick: (_, close) => close() },
      { label: isEdit ? 'Save changes' : 'Add to catalogue', style: 'btn-primary',
        onClick: async (root, close) => {
          const payload = {
            isbn: value(root, 'isbn'), title: value(root, 'title'),
            authorId: value(root, 'authorId'), genreId: value(root, 'genreId'),
            publisher: value(root, 'publisher'), year: Number(value(root, 'year')) || 0,
            copies: Number(value(root, 'copies')) || 1, pages: Number(value(root, 'pages')) || 0,
            price: Number(value(root, 'price')) || 0, language: value(root, 'language'),
            shelf: value(root, 'shelf'), description: value(root, 'description'),
            referenceOnly: checked(root, 'referenceOnly')
          };
          try {
            const res = await api(isEdit ? '/books/update' : '/books', { body: payload });
            toast(res.message);
            close();
            reload();
          } catch (e) { m.error(e.message); }
        } }
    ]);
}

async function openBookDetail(isbn) {
  const b = await api('/books/detail?isbn=' + encodeURIComponent(isbn));
  const section = (title, html) => html ? `<label class="field"><span>${title}</span>${html}</label>` : '';
  modal(b.title, `${b.author} · ${b.isbn}`, `
    <div class="grid grid-3" style="margin-bottom:16px">
      ${statCard('On shelf', `${b.available} / ${b.total}`, 'copies', b.available > 0 ? '#16A34A' : '#DC2626', 'book')}
      ${statCard('Times borrowed', b.timesBorrowed, 'all time', '#4F46E5', 'swap')}
      ${statCard('Replacement value', b.price, 'per copy', '#F59E0B', 'rupee')}
    </div>
    <div class="kv" style="margin-bottom:16px">
      <div><span>GENRE</span><strong>${esc(b.genre)}</strong></div>
      <div><span>LANGUAGE</span><strong>${esc(b.language)}</strong></div>
      <div><span>PUBLISHER</span><strong>${esc(b.publisher)}</strong></div>
      <div><span>PUBLISHED</span><strong>${esc(b.year)}</strong></div>
      <div><span>PAGES</span><strong>${esc(b.pages || '-')}</strong></div>
      <div><span>SHELF</span><strong>${esc(b.shelf)}</strong></div>
    </div>
    ${section(`WAITING LIST (${b.queue.length})`, b.queue.length ? b.queue.map(q =>
        `<div class="activity"><strong>${q.position}. ${esc(q.member)}</strong><time>${esc(q.status)}</time></div>`).join('') : '')}
    ${section('CURRENTLY WITH', b.holders.length ? b.holders.map(h =>
        `<div class="activity"><strong>${esc(h.member)}</strong><time>due ${esc(h.due)}${h.overdue ? ' · overdue' : ''}</time></div>`).join('') : '')}
    ${section('READERS ALSO BORROWED', b.also.length ? b.also.map(a =>
        `<div class="activity"><strong>${esc(a.title)}</strong><span>${esc(a.author)}</span></div>`).join('') : '')}
    ${b.description ? `<label class="field"><span>DESCRIPTION</span><p class="muted">${esc(b.description)}</p></label>` : ''}`,
    [{ label: 'Close', onClick: (_, close) => close() }]);
}

/* ------------------------------------------------------------------ members */

RENDER.members = async () => {
  $('#pageSubtitle').textContent = 'Borrowing accounts and their privileges';
  const lookups = await api('/lookups');

  $('#page').innerHTML = `<section class="card">
    <div class="toolbar">
      <div class="search-wrap"><svg viewBox="0 0 24 24" class="ic"><use href="#i-search"></use></svg>
        <input id="memberSearch" type="search" placeholder="Name, email or member id"></div>
      <select id="memberFilter"><option value="all">All members</option><option value="active">Active only</option>
        <option value="fines">With fines</option><option value="expired">Membership expired</option>
        <option value="locked">Locked accounts</option></select>
      <div class="spacer"></div>
      ${can('MANAGE_MEMBERS') ? `<button class="btn btn-primary btn-sm" id="addMember">${icon('plus')} Register member</button>
        <button class="btn btn-secondary btn-sm" id="editMember">${icon('edit')} Edit</button>
        <button class="btn btn-secondary btn-sm" id="renewMember">${icon('refresh')} Renew 12 months</button>
        <button class="btn btn-secondary btn-sm" id="unlockMember">${icon('shield')} Unlock</button>
        <button class="btn btn-danger btn-sm" id="toggleMember">${icon('close')} Activate / deactivate</button>` : ''}
    </div>
    <div id="memberResults" style="margin-top:14px"></div></section>`;

  const load = async () => {
    const data = await api('/members?' + new URLSearchParams({
      q: $('#memberSearch').value, filter: $('#memberFilter').value
    }));
    $('#memberResults').innerHTML = table([
      { key: 'id', label: 'ID' }, { key: 'name', label: 'Name' }, { key: 'email', label: 'Email' },
      { key: 'category', label: 'Category' }, { key: 'role', label: 'Role' },
      { key: 'books', label: 'Books' }, { key: 'fine', label: 'Fine', num: true },
      { key: 'expires', label: 'Expires' }, { key: 'statusPill', label: 'Status', raw: true }
    ], data.items.map(m => ({ ...m, _id: m.id, statusPill: pill(m.status) })))
      + `<div class="pager"><span>${data.count} member(s) listed</span></div>`;
    enableSelection($('#memberResults'));
  };

  let timer;
  $('#memberSearch').addEventListener('input', () => { clearTimeout(timer); timer = setTimeout(load, 220); });
  $('#memberFilter').addEventListener('change', load);

  if (can('MANAGE_MEMBERS')) {
    $('#addMember').addEventListener('click', () => memberForm(null, lookups, load));
    $('#editMember').addEventListener('click', async () => {
      const id = requireSelection('Select a member first');
      if (!id) return;
      const data = await api('/members?q=' + id);
      memberForm(data.items.find(m => m.id === id), lookups, load);
    });
    $('#renewMember').addEventListener('click', async () => {
      const id = requireSelection('Select a member first');
      if (id) { await run(() => api('/members/renew', { body: { id } })); load(); }
    });
    $('#unlockMember').addEventListener('click', async () => {
      const id = requireSelection('Select a member first');
      if (id) { await run(() => api('/members/unlock', { body: { id } })); load(); }
    });
    $('#toggleMember').addEventListener('click', async () => {
      const id = requireSelection('Select a member first');
      if (id) { await run(() => api('/members/toggle', { body: { id } })); load(); }
    });
  }
  await load();
};

function memberForm(member, lookups, reload) {
  const isEdit = !!member;
  const [first = '', ...rest] = (member?.name || '').split(' ');
  const body = `<div class="grid grid-2">
      <label class="field"><span>FIRST NAME</span><input name="firstName" value="${esc(first)}"></label>
      <label class="field"><span>LAST NAME</span><input name="lastName" value="${esc(rest.join(' '))}"></label>
      <label class="field"><span>EMAIL (used to sign in)</span><input name="email" value="${esc(member?.email || '')}"></label>
      <label class="field"><span>PHONE</span><input name="phone" value="${esc(member?.phone === '-' ? '' : member?.phone || '')}"></label>
      <label class="field"><span>MEMBER CATEGORY</span><select name="type">
        ${lookups.memberTypes.map(t => `<option value="${t.id}" ${member?.category === t.name ? 'selected' : ''}>
          ${esc(t.name)} · ${t.maxBooks} books, ${t.loanDays} days, ${esc(t.finePerDay)}/day</option>`).join('')}</select></label>
      <label class="field"><span>ROLE</span><select name="role">
        ${lookups.roles.map(r => `<option value="${r.id}" ${member?.role === r.name ? 'selected' : ''}>${esc(r.name)}</option>`).join('')}</select></label>
      <label class="field"><span>MEMBERSHIP EXPIRES (yyyy-mm-dd)</span><input name="expires" type="date"></label>
      ${isEdit ? '' : '<label class="field"><span>INITIAL PASSWORD (blank uses welcome123)</span><input name="password" type="password"></label>'}
    </div>
    <label class="field"><span>ADDRESS</span><input name="address"></label>`;

  const m = modal(isEdit ? 'Edit member' : 'Register a member',
    isEdit ? member.name : 'Create a borrowing account', body, [
      { label: 'Cancel', onClick: (_, close) => close() },
      { label: isEdit ? 'Save changes' : 'Register member', style: 'btn-primary',
        onClick: async (root, close) => {
          const payload = {
            id: member?.id || '', firstName: value(root, 'firstName'), lastName: value(root, 'lastName'),
            email: value(root, 'email'), phone: value(root, 'phone'), address: value(root, 'address'),
            type: value(root, 'type'), role: value(root, 'role'), expires: value(root, 'expires'),
            password: isEdit ? '' : value(root, 'password')
          };
          try {
            const res = await api('/members', { body: payload });
            toast(res.message);
            close();
            reload();
          } catch (e) { m.error(e.message); }
        } }
    ]);
}

/* -------------------------------------------------------------- circulation */

RENDER.circulation = async () => {
  $('#pageSubtitle').textContent = 'Issue, return and renew books';
  const lookups = await api('/lookups');

  $('#page').innerHTML = `<div class="grid" style="grid-template-columns:340px 1fr">
    <section class="card">
      <div class="card-head"><h3>Quick issue</h3></div>
      <label class="field"><span>MEMBER</span><input id="issueMember" placeholder="Member id, email or name"></label>
      <p class="muted" id="memberSummary" style="min-height:18px;font-size:12px"></p>
      <label class="field"><span>BOOK</span><input id="issueBook" placeholder="ISBN or title"></label>
      <p class="muted" id="bookSummary" style="min-height:18px;font-size:12px"></p>
      <p id="eligibility" style="min-height:36px;font-size:12px;font-weight:600"></p>
      <button class="btn btn-primary btn-block" id="doIssue">${icon('swap')} Issue book</button>
      <button class="btn btn-secondary btn-block" id="doReserve" style="margin-top:8px">${icon('bookmark')} Place reservation</button>
      <div style="margin-top:20px">
        <div class="stat-caption">BORROWING RULES</div>
        <table class="policy"><tbody>${lookups.memberTypes.map(t =>
          `<tr><td>${esc(t.name)}</td><td class="num">${t.maxBooks} books</td>
           <td class="num">${t.loanDays} days</td><td class="num">${esc(t.finePerDay)}/day</td></tr>`).join('')}</tbody></table>
      </div>
    </section>

    <section class="card">
      <div class="toolbar">
        <div class="search-wrap"><svg viewBox="0 0 24 24" class="ic"><use href="#i-search"></use></svg>
          <input id="loanSearch" type="search" placeholder="Filter by loan, title or member"></div>
        <select id="loanFilter"><option value="open">Open loans</option><option value="overdue">Overdue only</option>
          <option value="week">Due this week</option><option value="all">All loans</option></select>
        <div class="spacer"></div>
        <button class="btn btn-success btn-sm" id="doReturn">${icon('check')} Return</button>
        <button class="btn btn-secondary btn-sm" id="doRenew">${icon('refresh')} Renew</button>
        <button class="btn btn-secondary btn-sm" id="doDamaged">${icon('alert')} Damaged</button>
        <button class="btn btn-danger btn-sm" id="doLost">${icon('alert')} Lost</button>
      </div>
      <div id="loanResults" style="margin-top:14px"></div>
    </section></div>`;

  const load = async () => {
    const data = await api('/loans?' + new URLSearchParams({
      filter: $('#loanFilter').value, q: $('#loanSearch').value
    }));
    $('#loanResults').innerHTML = table([
      { key: 'id', label: 'Loan' }, { key: 'title', label: 'Title' }, { key: 'member', label: 'Member' },
      { key: 'issued', label: 'Issued' }, { key: 'due', label: 'Due' },
      { key: 'renewals', label: 'Renewals', num: true }, { key: 'fine', label: 'Fine', num: true },
      { key: 'statusPill', label: 'Status', raw: true }
    ], data.items.map(l => ({ ...l, _id: l.id, statusPill: pill(l.status) })))
      + `<div class="pager"><span>${data.count} loan(s) listed</span></div>`;
    enableSelection($('#loanResults'));
  };

  /** Asks the server to run the borrowing rules as the operator types. */
  const checkEligibility = async () => {
    const member = $('#issueMember').value.trim();
    const book = $('#issueBook').value.trim();
    if (!member && !book) return;
    const r = await api('/eligibility?' + new URLSearchParams({ member, book }));
    $('#memberSummary').textContent = member ? (r.member ? `${r.member.name} · ${r.member.summary}` : `No member matches "${member}"`) : '';
    $('#memberSummary').style.color = member && !r.member ? 'var(--danger)' : 'var(--muted)';
    $('#bookSummary').textContent = book ? (r.book ? `${r.book.title} · ${r.book.summary}` : `No title matches "${book}"`) : '';
    $('#bookSummary').style.color = book && !r.book ? 'var(--danger)' : 'var(--muted)';
    const box = $('#eligibility');
    box.textContent = r.message || '';
    box.style.color = r.allowed ? 'var(--success)' : 'var(--danger)';
    $('#doIssue').disabled = !r.allowed;
    $('#doReserve').disabled = !r.canReserve;
    State.issueTarget = { memberId: r.member?.id, isbn: r.book?.isbn };
  };

  let timer;
  ['issueMember', 'issueBook'].forEach(id => $('#' + id).addEventListener('input', () => {
    clearTimeout(timer); timer = setTimeout(checkEligibility, 250);
  }));
  $('#loanFilter').addEventListener('change', load);
  $('#loanSearch').addEventListener('input', () => { clearTimeout(timer); timer = setTimeout(load, 220); });

  $('#doIssue').addEventListener('click', async () => {
    const r = await run(() => api('/loans/issue', { body: State.issueTarget }));
    if (r) { $('#issueMember').value = ''; $('#issueBook').value = ''; $('#eligibility').textContent = '';
             $('#memberSummary').textContent = ''; $('#bookSummary').textContent = ''; load(); }
  });
  $('#doReserve').addEventListener('click', async () => {
    await run(() => api('/reservations/place', { body: State.issueTarget }));
  });

  const close = async (condition) => {
    const id = requireSelection('Select a loan first');
    if (!id) return;
    if (!confirm(`${condition === 'RETURNED' ? 'Return' : 'Mark as ' + condition.toLowerCase()} loan ${id}?`)) return;
    await run(() => api('/loans/return', { body: { id, condition } }));
    load();
  };
  $('#doReturn').addEventListener('click', () => close('RETURNED'));
  $('#doLost').addEventListener('click', () => close('LOST'));
  $('#doDamaged').addEventListener('click', () => close('DAMAGED'));
  $('#doRenew').addEventListener('click', async () => {
    const id = requireSelection('Select a loan first');
    if (!id) return;
    await run(() => api('/loans/renew', { body: { id } }));
    load();
  });

  $('#doIssue').disabled = true;
  $('#doReserve').disabled = true;
  await load();
};

/* ------------------------------------------------------------- reservations */

RENDER.reservations = async () => {
  $('#pageSubtitle').textContent = 'Waiting lists for titles that are fully issued';

  const render = async () => {
    const d = await api('/reservations?' + new URLSearchParams({ filter: State.resFilter || 'pending' }));
    $('#page').innerHTML = `
      <div class="grid grid-3">
        ${statCard('Pending holds', d.pending, `${d.titlesAffected} title(s) affected`, '#4F46E5', 'bookmark')}
        ${statCard('Ready for pickup', d.ready, 'Collect within 3 days', '#16A34A', 'check')}
        ${statCard('Longest queue', d.longestQueue, 'Consider buying more copies', '#F59E0B', 'users')}
      </div>
      <section class="card">
        <div class="toolbar">
          <select id="resFilter">
            <option value="pending">Pending</option><option value="ready">Ready for pickup</option>
            <option value="all">All reservations</option></select>
          <div class="spacer"></div>
          <button class="btn btn-primary btn-sm" id="resIssue">${icon('swap')} Issue to member</button>
          <button class="btn btn-secondary btn-sm" id="resSweep">${icon('clock')} Expire stale holds</button>
          <button class="btn btn-danger btn-sm" id="resCancel">${icon('close')} Cancel hold</button>
        </div>
        <div style="margin-top:14px">${table([
          { key: 'id', label: 'Ref' }, { key: 'title', label: 'Title' }, { key: 'member', label: 'Member' },
          { key: 'placed', label: 'Placed' }, { key: 'position', label: 'Position', num: true },
          { key: 'ready', label: 'Ready on' }, { key: 'expires', label: 'Expires' },
          { key: 'statusPill', label: 'Status', raw: true }
        ], d.items.map(r => ({ ...r, _id: r.id, statusPill: pill(r.status) })))}</div>
      </section>`;
    $('#resFilter').value = State.resFilter || 'pending';
    enableSelection($('#page'));
    State.reservations = d.items;

    $('#resFilter').addEventListener('change', e => { State.resFilter = e.target.value; render(); });
    $('#resSweep').addEventListener('click', async () => {
      await run(() => api('/reservations/sweep', { body: {} }));
      render();
    });
    $('#resCancel').addEventListener('click', async () => {
      const id = requireSelection('Select a reservation first');
      if (!id) return;
      await run(() => api('/reservations/cancel', { body: { id } }));
      render();
    });
    $('#resIssue').addEventListener('click', async () => {
      const id = requireSelection('Select a reservation first');
      if (!id) return;
      const r = State.reservations.find(x => x.id === id);
      await run(() => api('/loans/issue', { body: { memberId: r.memberId, isbn: r.isbn } }));
      render();
    });
  };
  await render();
};

/* -------------------------------------------------------------------- fines */

RENDER.fines = async () => {
  $('#pageSubtitle').textContent = 'Balances, collections and waivers';

  const render = async () => {
    const d = await api('/fines');
    $('#page').innerHTML = `
      <div class="grid grid-4">
        ${statCard('Outstanding', d.outstanding, `${d.debtors.length} member(s) owe money`, '#DC2626', 'rupee')}
        ${statCard('Collected this month', d.thisMonth, 'Receipts issued', '#16A34A', 'check')}
        ${statCard('Collected all time', d.allTime, 'Excludes waived amounts', '#4F46E5', 'chart')}
        ${statCard('Waived', d.waived, 'Granted by staff', '#F59E0B', 'shield')}
      </div>
      <section class="card">
        <div class="card-head"><h3>Members with an outstanding balance</h3>
          <span>${can('COLLECT_FINE') ? `<button class="btn btn-primary" id="collect">${icon('rupee')} Collect payment</button>` : ''}
                ${can('WAIVE_FINE') ? `<button class="btn btn-secondary" id="waive">${icon('check')} Waive</button>` : ''}</span></div>
        ${d.debtors.length === 0 ? emptyState('No outstanding fines', 'Every account is settled.') : table([
          { key: 'name', label: 'Member' }, { key: 'category', label: 'Category' },
          { key: 'openLoans', label: 'Open loans', num: true }, { key: 'overdue', label: 'Overdue', num: true },
          { key: 'amount', label: 'Outstanding', num: true }
        ], d.debtors.map(m => ({ ...m, _id: m.id })))}
      </section>
      ${card('Recent receipts', table([
        { key: 'id', label: 'Receipt' }, { key: 'member', label: 'Member' }, { key: 'loan', label: 'Loan' },
        { key: 'amount', label: 'Amount', num: true }, { key: 'method', label: 'Method' }, { key: 'at', label: 'Collected on' }
      ], d.receipts))}`;
    enableSelection($('#page'));
    State.debtors = d.debtors;

    const settle = (waiver) => async () => {
      const id = requireSelection('Select a member first');
      if (!id) return;
      const member = State.debtors.find(m => m.id === id);
      const body = `
        <p class="muted">${esc(member.name)} owes <strong>${esc(member.amount)}</strong>.</p>
        <label class="field"><span>AMOUNT</span><input name="amount" type="number" step="0.01" value="${member.raw}"></label>
        ${waiver ? '<label class="field"><span>REASON</span><input name="reason" value="Goodwill"></label>'
                 : `<label class="field"><span>METHOD</span><select name="method">
                    <option>CASH</option><option>CARD</option><option>UPI</option><option>ONLINE</option></select></label>`}`;
      const m = modal(waiver ? 'Waive a fine' : 'Collect a payment', member.name, body, [
        { label: 'Cancel', onClick: (_, close) => close() },
        { label: waiver ? 'Waive amount' : 'Issue receipt', style: 'btn-primary',
          onClick: async (root, close) => {
            try {
              const payload = { memberId: id, amount: Number(value(root, 'amount')) };
              if (waiver) payload.reason = value(root, 'reason'); else payload.method = value(root, 'method');
              const res = await api(waiver ? '/fines/waive' : '/fines/pay', { body: payload });
              toast(res.message);
              close();
              render();
            } catch (e) { m.error(e.message); }
          } }
      ]);
    };
    if (can('COLLECT_FINE')) $('#collect').addEventListener('click', settle(false));
    if (can('WAIVE_FINE')) $('#waive').addEventListener('click', settle(true));
  };
  await render();
};

/* ------------------------------------------------------------------ reports */

RENDER.reports = async () => {
  $('#pageSubtitle').textContent = 'How the collection and its readers are performing';
  const r = await api('/reports');
  $('#page').innerHTML = `
    <div class="grid grid-4">
      ${statCard('Stock utilisation', r.utilisation + '%', 'Copies currently on loan', '#4F46E5', 'chart')}
      ${statCard('On-time returns', r.onTime + '%', 'Of all closed loans', '#16A34A', 'check')}
      ${statCard('Average loan length', r.averageLoan + ' days', 'Issue to return', '#0EA5E9', 'clock')}
      ${statCard('Collection value', r.collectionValue, 'Replacement cost of all copies', '#F59E0B', 'rupee')}
    </div>
    <div class="grid grid-2">
      ${card('Issues and returns by month', lineChart(r.issued, r.returned, ['Issued', 'Returned']))}
      ${card('Most borrowed titles', hbarChart(r.topBooks))}
      ${card('Busiest readers', hbarChart(r.topMembers))}
      ${card('Members by category', donutChart(r.membersByType))}
      ${card('Loan outcomes', barChart(r.loanStatus))}
      ${card('Titles to consider buying', r.demand.length
          ? hbarChart(r.demand, ' waiting')
          : emptyState('No unmet demand', 'Nothing has a waiting list right now.'),
          can('EXPORT_DATA') ? `<button class="btn btn-secondary btn-sm" id="exportAll">${icon('download')} Export CSV</button>` : '')}
    </div>`;
  const exportBtn = $('#exportAll');
  if (exportBtn) exportBtn.addEventListener('click', () => run(() => api('/tools/export', { body: {} })));
};

/* ----------------------------------------------------------------- settings */

RENDER.settings = async () => {
  $('#pageSubtitle').textContent = 'Account, policies, data tools and the audit trail';
  const [s, lookups, auditData] = await Promise.all([api('/settings'), api('/lookups'), api('/audit')]);

  $('#page').innerHTML = `
    <div class="grid grid-3">
      ${card('Your account', `<div class="kv">
        <div><span>SIGNED IN AS</span><strong>${esc(s.name)}</strong></div>
        <div><span>EMAIL</span><strong>${esc(s.email)}</strong></div>
        <div><span>ROLE</span><strong>${esc(s.role)}</strong></div>
        <div><span>CATEGORY</span><strong>${esc(s.category)}</strong></div>
        <div><span>LAST SIGN-IN</span><strong>${esc(s.lastLogin)}</strong></div>
        <div><span>DATA FOLDER</span><strong style="font-size:11px;word-break:break-all">${esc(s.dataFolder)}</strong></div>
      </div>`)}
      ${card('Circulation policy', `<table class="policy"><thead><tr><th>Category</th><th class="num">Books</th>
        <th class="num">Days</th><th class="num">Fine/day</th><th class="num">Renewals</th></tr></thead><tbody>
        ${lookups.memberTypes.map(t => `<tr><td>${esc(t.name)}</td><td class="num">${t.maxBooks}</td>
          <td class="num">${t.loanDays}</td><td class="num">${esc(t.finePerDay)}</td>
          <td class="num">${t.renewals}</td></tr>`).join('')}</tbody></table>
        <ul class="muted" style="font-size:11px;padding-left:16px;margin-top:12px">
          <li>Borrowing is blocked above ${esc(s.fineLimit)} in fines.</li>
          <li>Reservations must be collected within ${s.pickupDays} days.</li>
          <li>Fines are capped at the replacement price of the book.</li></ul>`)}
      ${card('Data tools', `
        <button class="btn btn-secondary btn-block" id="toolBackup" style="margin-bottom:8px" ${can('MANAGE_SETTINGS') ? '' : 'disabled'}>${icon('download')} Back up now</button>
        <button class="btn btn-secondary btn-block" id="toolExport" style="margin-bottom:8px" ${can('EXPORT_DATA') ? '' : 'disabled'}>${icon('download')} Export everything</button>
        <button class="btn btn-secondary btn-block" id="toolSweep">${icon('bell')} Run alert sweep</button>`)}
    </div>
    ${card('Audit trail', auditData.allowed
      ? table([{ key: 'at', label: 'When' }, { key: 'actor', label: 'Actor' }, { key: 'action', label: 'Action' },
               { key: 'entity', label: 'Entity' }, { key: 'reference', label: 'Reference' }, { key: 'detail', label: 'Detail' }],
              auditData.items)
      : `<div class="empty"><h4>Restricted</h4><p>Only administrators may view the audit trail.</p></div>`)}`;

  $('#toolBackup').addEventListener('click', () => run(() => api('/tools/backup', { body: {} })));
  $('#toolExport').addEventListener('click', () => run(() => api('/tools/export', { body: {} })));
  $('#toolSweep').addEventListener('click', async () => {
    await run(() => api('/tools/sweep', { body: {} }));
    refreshBell();
  });
};

/* ------------------------------------------------------------------- start */

api('/session').then(s => { State.session = s; startApp(); }).catch(() => { /* not signed in yet */ });

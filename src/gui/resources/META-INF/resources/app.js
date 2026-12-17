const $ = selector => document.querySelector(selector);
const grid = $('#grid');
const search = $('#search');
let items = [];
let state = { running: false, lastId: '' };
let timer;

function toast(text, error = false) {
  const t = $('#toast');
  t.textContent = text;
  t.className = error ? 'show error' : 'show';
  clearTimeout(timer);
  timer = setTimeout(() => t.className = '', 3500);
}

function element(tag, className = '', text = '') {
  const e = document.createElement(tag);
  e.className = className;
  e.textContent = text;
  return e;
}

async function post(action, id = '', success = '') {
  try {
    const res = await fetch(`/api/${action}?id=${encodeURIComponent(id)}`, {
      method: 'POST', headers: { 'X-Wallmanager': '1' }
    });
    if (!res.ok) throw new Error(res.status === 409 ? 'Aplique um wallpaper antes.' : 'Não foi possível concluir a ação.');
    const text = await res.text();
    if (action === 'background') { toast(text); return; }
    if (success) toast(success);
    await refresh();
  } catch (e) {
    toast(e.message, true);
  }
}

function card(w) {
  const active = state.running && state.lastId === w.id;
  const article = element('article', active ? 'active' : '');
  const thumb = element('div', 'thumb');
  const img = element('img');
  img.src = `/api/wallpapers/${w.id}/thumb`;
  img.alt = '';
  img.loading = 'lazy';
  img.onerror = () => img.remove();

  const overlay = element('div', 'overlay');
  const apply = element('button', 'primary', 'Aplicar');
  apply.onclick = () => post('apply', w.id, `Aplicado: ${w.title}`);
  const preview = element('button', '', 'Preview');
  preview.onclick = () => post('preview', w.id);
  overlay.append(apply, preview);

  thumb.append(img, overlay);
  if (active) thumb.append(element('span', 'tag', 'Ativo'));
  const title = element('h2', '', w.title);
  title.title = w.title;
  article.append(thumb, title);
  return article;
}

function render() {
  const term = search.value.toLowerCase();
  const visible = items.filter(w => w.title.toLowerCase().includes(term));
  grid.replaceChildren(...visible.map(card));
  $('#count').textContent = visible.length
    ? `${visible.length} wallpapers` : 'Nenhum wallpaper encontrado.';
}

async function refresh() {
  state = await (await fetch('/api/status')).json();
  $('#status').textContent = state.running ? 'Rodando' : 'Parado';
  $('#status').classList.toggle('on', state.running);
  render();
}

async function start() {
  try {
    const res = await fetch('/api/wallpapers');
    if (!res.ok) throw new Error();
    items = await res.json();
    await refresh();
  } catch {
    toast('Erro ao ler o Workshop.', true);
  }
}

search.oninput = render;
document.addEventListener('keydown', e => {
  if (e.key === '/' && document.activeElement !== search) { e.preventDefault(); search.focus(); }
});
$('#stop').onclick = () => post('stop', '', 'Wallpaper parado.');
$('#background').onclick = () => post('background');
start();

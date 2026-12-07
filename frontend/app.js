const USUARIOS = 'http://localhost:8081';
const MISSOES = 'http://localhost:8082';

const $ = (sel) => document.querySelector(sel);
let token = localStorage.getItem('questhub.token');
let concluidas = new Set();

function toast(msg, error = false) {
  const t = $('#toast');
  t.textContent = msg;
  t.className = 'show' + (error ? ' error' : '');
  clearTimeout(toast.timer);
  toast.timer = setTimeout(() => (t.className = ''), 3000);
}

async function api(base, path, { method = 'GET', body } = {}) {
  const headers = {};
  if (body) headers['Content-Type'] = 'application/json';
  if (token) headers['Authorization'] = 'Bearer ' + token;
  let res;
  try {
    res = await fetch(base + path, { method, headers, body: body ? JSON.stringify(body) : undefined });
  } catch (e) {
    throw new Error('Serviço indisponível. Os backends estão rodando?');
  }
  if (res.status === 401 && token) { logout(); throw new Error('Sessão expirada, entre novamente.'); }
  if (!res.ok) {
    const msgs = { 401: 'Credenciais inválidas', 409: 'Já existe / já concluída', 503: 'Serviço de usuários indisponível, tente novamente', 404: 'Não encontrado' };
    throw new Error(msgs[res.status] || 'Erro ' + res.status);
  }
  const text = await res.text();
  return text ? JSON.parse(text) : null;
}

function jwtPayload() {
  try { return JSON.parse(atob(token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/'))); }
  catch { return {}; }
}

function el(tag, props = {}, ...children) {
  const node = document.createElement(tag);
  Object.assign(node, props);
  node.append(...children);
  return node;
}

function showAuth(isAuth) {
  $('#auth').hidden = !isAuth;
  $('#app').hidden = isAuth;
  $('#userbar').hidden = isAuth;
}

function logout() {
  token = null;
  localStorage.removeItem('questhub.token');
  showAuth(true);
}

async function entrar(email, senha) {
  const res = await api(USUARIOS, '/auth/login', { method: 'POST', body: { email, senha } });
  token = res.token;
  localStorage.setItem('questhub.token', token);
  await iniciar();
}

async function iniciar() {
  showAuth(false);
  $('#userinfo').textContent = jwtPayload().full_name || '';
  await Promise.all([carregarPerfil(), carregarHistorico()]);
  await Promise.all([carregarMissoes(), carregarRanking()]);
}

async function carregarPerfil() {
  const p = await api(USUARIOS, '/usuarios/me');
  $('#pontos').textContent = p.pontos;
}

async function carregarHistorico() {
  const h = await api(MISSOES, '/missoes/historico');
  concluidas = new Set(h.map((c) => c.missaoId));
  $('#qtd-concluidas').textContent = h.length;
  const ul = $('#lista-historico');
  ul.replaceChildren();
  if (!h.length) ul.append(el('li', {}, 'Nenhuma missão concluída ainda.'));
  h.forEach((c) => ul.append(el('li', {},
    el('span', {}, 'Missão #' + c.missaoId, el('small', {}, new Date(c.data).toLocaleString('pt-BR'))),
    el('span', { className: 'badge ok' }, c.status))));
}

async function carregarMissoes() {
  const missoes = await api(MISSOES, '/missoes');
  const ul = $('#lista-missoes');
  ul.replaceChildren();
  if (!missoes.length) ul.append(el('li', {}, 'Nenhuma missão. Crie a primeira!'));
  missoes.forEach((m) => {
    const feita = concluidas.has(m.id);
    const concluir = el('button', { textContent: feita ? 'Concluída ✓' : 'Concluir', disabled: feita });
    concluir.onclick = () => concluirMissao(m.id, concluir);
    const editar = el('button', { className: 'ghost', textContent: 'Editar' });
    editar.onclick = () => abrirForm(m);
    const excluir = el('button', { className: 'ghost danger', textContent: 'Excluir' });
    excluir.onclick = () => excluirMissao(m.id);
    ul.append(el('li', {},
      el('span', {}, m.titulo, el('small', {}, m.descricao || '')),
      el('span', { className: 'actions' }, el('span', { className: 'badge' }, '+' + m.recompensa), concluir, editar, excluir)));
  });
}

async function carregarRanking() {
  const r = await api(USUARIOS, '/ranking');
  const ol = $('#lista-ranking');
  ol.replaceChildren();
  r.forEach((i) => ol.append(el('li', {},
    el('span', {}, i.posicao + 'º  ' + i.nome),
    el('span', { className: 'badge' }, i.pontos + ' pts'))));
}

async function concluirMissao(id, btn) {
  btn.disabled = true;
  try {
    await api(MISSOES, `/missoes/${id}/concluir`, { method: 'POST' });
    toast('Missão concluída! 🎉');
    await carregarHistorico();
    await Promise.all([carregarPerfil(), carregarMissoes(), carregarRanking()]);
  } catch (e) {
    toast(e.message, true);
    btn.disabled = false;
  }
}

async function excluirMissao(id) {
  if (!confirm('Excluir esta missão?')) return;
  try {
    await api(MISSOES, '/missoes/' + id, { method: 'DELETE' });
    await carregarMissoes();
  } catch (e) { toast(e.message, true); }
}

function abrirForm(m) {
  const f = $('#form-missao');
  f.hidden = false;
  f.id.value = m ? m.id : '';
  f.titulo.value = m ? m.titulo : '';
  f.descricao.value = m ? m.descricao || '' : '';
  f.recompensa.value = m ? m.recompensa : 10;
  f.titulo.focus();
}

$('#btn-nova').onclick = () => abrirForm(null);
$('#cancelar-missao').onclick = () => ($('#form-missao').hidden = true);
$('#logout').onclick = logout;

$('#form-missao').onsubmit = async (ev) => {
  ev.preventDefault();
  const f = ev.target;
  const body = { titulo: f.titulo.value, descricao: f.descricao.value, recompensa: Number(f.recompensa.value) };
  try {
    if (f.id.value) await api(MISSOES, '/missoes/' + f.id.value, { method: 'PUT', body });
    else await api(MISSOES, '/missoes', { method: 'POST', body });
    f.hidden = true;
    await carregarMissoes();
  } catch (e) { toast(e.message, true); }
};

$('#tab-login').onclick = () => trocarAba(true);
$('#tab-register').onclick = () => trocarAba(false);
function trocarAba(login) {
  $('#form-login').hidden = !login;
  $('#form-register').hidden = login;
  $('#tab-login').classList.toggle('active', login);
  $('#tab-register').classList.toggle('active', !login);
}

$('#form-login').onsubmit = async (ev) => {
  ev.preventDefault();
  const f = ev.target;
  try { await entrar(f.email.value, f.senha.value); } catch (e) { toast(e.message, true); }
};

$('#form-register').onsubmit = async (ev) => {
  ev.preventDefault();
  const f = ev.target;
  try {
    await api(USUARIOS, '/usuarios', { method: 'POST', body: { nome: f.nome.value, email: f.email.value, senha: f.senha.value } });
    toast('Conta criada!');
    await entrar(f.email.value, f.senha.value);
  } catch (e) { toast(e.message, true); }
};

if (token) iniciar().catch(() => logout()); else showAuth(true);

const state = { csrf: '', name: '', username: '', view: 'inicio', patients: [], physicians: [], appointments: [], search: '' };
const $ = (selector, root = document) => root.querySelector(selector);
const escapeHtml = value => String(value ?? '').replace(/[&<>"']/g, char => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[char]);
const dateText = value => value ? new Date(`${value}T00:00:00`).toLocaleDateString('pt-BR') : '—';
const prettyToday = new Intl.DateTimeFormat('pt-BR', { dateStyle: 'full' }).format(new Date());
$('#today').textContent = prettyToday;

async function api(url, options = {}) {
  const method = options.method || 'GET';
  const headers = { ...(options.body ? { 'Content-Type': 'application/json' } : {}), ...(options.headers || {}) };
  if (!['GET', 'HEAD'].includes(method) && state.csrf && !url.endsWith('/auth/login')) headers['X-CSRF-TOKEN'] = state.csrf;
  const response = await fetch(url, { ...options, method, headers, credentials: 'same-origin' });
  if (response.status === 204) return null;
  const body = await response.json().catch(() => ({}));
  if (!response.ok) {
    if (response.status === 401 && !url.endsWith('/auth/login')) showLogin();
    throw new Error(body.detail || body.message || `Falha na requisição (${response.status})`);
  }
  return body;
}
function notify(message) {
  const toast = $('#toast'); toast.textContent = message; toast.classList.add('show');
  clearTimeout(notify.timer); notify.timer = setTimeout(() => toast.classList.remove('show'), 3300);
}
function showLogin() {
  state.csrf = ''; $('#app').classList.add('hidden'); $('#login-screen').classList.remove('hidden');
  $('#login-form').reset(); $('#login-error').textContent = '';
}
function showApp(user) {
  state.name = user.name; state.username = user.username; state.csrf = user.csrfToken || state.csrf; $('#user-name').textContent = user.name;
  $('#login-screen').classList.add('hidden'); $('#app').classList.remove('hidden'); navigate(state.view || 'inicio');
}
$('#login-form').addEventListener('submit', async event => {
  event.preventDefault(); $('#login-error').textContent = '';
  const form = new FormData(event.currentTarget);
  try {
    const user = await api('/api/auth/login', { method: 'POST', body: JSON.stringify({ username: form.get('username'), password: form.get('password') }) });
    state.csrf = user.csrfToken; showApp(user);
  } catch (error) { $('#login-error').textContent = error.message; }
});
$('#logout').addEventListener('click', async () => {
  try { await api('/api/auth/logout', { method: 'POST' }); } catch (_) { /* sessão já encerrada */ }
  showLogin();
});
$('#navigation').addEventListener('click', event => {
  const button = event.target.closest('[data-view]'); if (button) navigate(button.dataset.view);
});

async function navigate(view) {
  state.view = view;
  document.querySelectorAll('.nav-item').forEach(item => item.classList.toggle('active', item.dataset.view === view));
  const titles = { inicio: 'Visão geral', pacientes: 'Pacientes', medicos: 'Médicos', consultas: 'Consultas' };
  $('#page-title').textContent = titles[view];
  try {
    if (view === 'inicio') await renderHome();
    if (view === 'pacientes') await renderPatients();
    if (view === 'medicos') await renderPhysicians();
    if (view === 'consultas') await renderAppointments();
  } catch (error) { $('#content').innerHTML = `<div class="panel error">${escapeHtml(error.message)}</div>`; }
}
async function loadReferenceData() {
  [state.patients, state.physicians] = await Promise.all([api('/api/patients'), api('/api/physicians')]);
}
async function renderHome() {
  [state.patients, state.physicians, state.appointments] = await Promise.all([
    api('/api/patients'), api('/api/physicians'), api('/api/appointments')
  ]);
  const upcoming = state.appointments.filter(item => item.status !== 'CANCELADA').slice(0, 5);
  $('#content').innerHTML = `<section class="welcome"><div><h3>Olá, ${escapeHtml(state.name)}.</h3><p>Acompanhe a rotina da clínica em um só lugar.</p></div><div class="welcome-mark">✚</div></section>
    <section class="stats"><article class="stat"><div class="stat-label">Pacientes cadastrados</div><div class="stat-value">${state.patients.length}</div></article><article class="stat"><div class="stat-label">Médicos ativos</div><div class="stat-value">${state.physicians.length}</div></article><article class="stat"><div class="stat-label">Consultas registradas</div><div class="stat-value">${state.appointments.length}</div></article></section>
    <section class="panel"><div class="panel-head"><div><h3>Próximas consultas</h3><span class="muted-small">Agenda em ordem cronológica</span></div><button class="button secondary" data-view="consultas">Abrir agenda</button></div>${appointmentTable(upcoming)}</section>`;
  $('#content [data-view]')?.addEventListener('click', () => navigate('consultas'));
}
function appointmentTable(items) {
  if (!items.length) return '<div class="empty">Nenhuma consulta cadastrada.</div>';
  return `<div class="table-wrap"><table><thead><tr><th>Data e horário</th><th>Paciente</th><th>Médico</th><th>Status</th></tr></thead><tbody>${items.map(item => `<tr><td>${dateText(item.appointmentDate)} · ${escapeHtml(String(item.appointmentTime).slice(0, 5))}</td><td>${escapeHtml(item.patient?.name)}</td><td>${escapeHtml(item.physician?.name)}</td><td><span class="pill ${item.status === 'CANCELADA' ? 'cancel' : ''}">${escapeHtml(item.status)}</span></td></tr>`).join('')}</tbody></table></div>`;
}
async function renderPatients() {
  state.patients = await api(`/api/patients?q=${encodeURIComponent(state.search)}`);
  $('#content').innerHTML = `<section class="grid-two"><div class="panel"><div class="panel-head"><div><h3>Pacientes cadastrados</h3><span class="muted-small">Pesquise por nome e confirme para filtrar</span></div><form id="patient-search" class="toolbar"><input name="q" placeholder="Buscar paciente" value="${escapeHtml(state.search)}"><button class="button secondary">Buscar</button></form></div>${patientTable(state.patients)}</div>
    <div class="panel"><div class="panel-head"><h3 id="patient-form-title">Novo paciente</h3></div>${patientForm()}</div></section>`;
  $('#patient-search').addEventListener('submit', async event => { event.preventDefault(); state.search = new FormData(event.currentTarget).get('q').trim(); await renderPatients(); });
  bindForm('patient-form', savePatient); bindTableActions('patients');
}
function patientTable(items) {
  if (!items.length) return '<div class="empty">Nenhum paciente encontrado.</div>';
  return `<div class="table-wrap"><table><thead><tr><th>Paciente</th><th>Telefone</th><th>E-mail</th><th>Ações</th></tr></thead><tbody>${items.map(p => `<tr><td><b>${escapeHtml(p.name)}</b><br><span class="muted-small">${dateText(p.birthDate)}</span></td><td>${escapeHtml(p.phone || '—')}</td><td>${escapeHtml(p.email || '—')}</td><td class="actions"><button class="text-button" data-edit="${p.id}">Editar</button><button class="text-button danger" data-delete="${p.id}">Excluir</button></td></tr>`).join('')}</tbody></table></div>`;
}
function patientForm(item = {}) {
  return `<form id="patient-form" data-id="${item.id || ''}" class="form-grid"><div class="field full"><label>Nome completo<input name="name" required maxlength="160" value="${escapeHtml(item.name)}"></label></div><div class="field"><label>Data de nascimento<input type="date" name="birthDate" value="${escapeHtml(item.birthDate)}"></label></div><div class="field"><label>Telefone<input name="phone" maxlength="30" value="${escapeHtml(item.phone)}"></label></div><div class="field full"><label>E-mail<input type="email" name="email" maxlength="160" value="${escapeHtml(item.email)}"></label></div><div class="field full"><label>Observações<input name="notes" maxlength="500" value="${escapeHtml(item.notes)}"></label></div><div class="field full form-actions"><button type="button" class="button secondary" id="cancel-patient">Limpar</button><button class="button primary">${item.id ? 'Salvar alterações' : 'Cadastrar paciente'}</button></div></form>`;
}
async function savePatient(event) {
  const form = event.currentTarget; const body = Object.fromEntries(new FormData(form));
  await api(form.dataset.id ? `/api/patients/${form.dataset.id}` : '/api/patients', { method: form.dataset.id ? 'PUT' : 'POST', body: JSON.stringify(body) });
  notify('Paciente salvo com sucesso.'); await renderPatients();
}

async function renderPhysicians() {
  state.physicians = await api('/api/physicians');
  $('#content').innerHTML = `<section class="grid-two"><div class="panel"><div class="panel-head"><div><h3>Equipe médica</h3><span class="muted-small">Cadastro e gerenciamento dos profissionais</span></div></div>${physicianTable(state.physicians)}</div><div class="panel"><div class="panel-head"><h3 id="physician-form-title">Novo médico</h3></div>${physicianForm()}</div></section>`;
  bindForm('physician-form', savePhysician); bindTableActions('physicians');
}
function physicianTable(items) {
  if (!items.length) return '<div class="empty">Nenhum médico cadastrado.</div>';
  return `<div class="table-wrap"><table><thead><tr><th>Médico</th><th>CRM</th><th>Especialidade</th><th>Ações</th></tr></thead><tbody>${items.map(d => `<tr><td><b>${escapeHtml(d.name)}</b><br><span class="muted-small">${escapeHtml(d.email || d.phone || '')}</span></td><td>${escapeHtml(d.crm)}</td><td>${escapeHtml(d.specialty)}</td><td class="actions"><button class="text-button" data-edit="${d.id}">Editar</button><button class="text-button danger" data-delete="${d.id}">Excluir</button></td></tr>`).join('')}</tbody></table></div>`;
}
function physicianForm(item = {}) {
  return `<form id="physician-form" data-id="${item.id || ''}" class="form-grid"><div class="field full"><label>Nome completo<input name="name" required maxlength="160" value="${escapeHtml(item.name)}"></label></div><div class="field"><label>CRM<input name="crm" required maxlength="30" value="${escapeHtml(item.crm)}"></label></div><div class="field"><label>Especialidade<input name="specialty" required maxlength="100" value="${escapeHtml(item.specialty)}"></label></div><div class="field"><label>Telefone<input name="phone" maxlength="30" value="${escapeHtml(item.phone)}"></label></div><div class="field"><label>E-mail<input name="email" type="email" maxlength="160" value="${escapeHtml(item.email)}"></label></div><div class="field full form-actions"><button type="button" class="button secondary" id="cancel-physician">Limpar</button><button class="button primary">${item.id ? 'Salvar alterações' : 'Cadastrar médico'}</button></div></form>`;
}
async function savePhysician(event) {
  const form = event.currentTarget; const body = Object.fromEntries(new FormData(form));
  await api(form.dataset.id ? `/api/physicians/${form.dataset.id}` : '/api/physicians', { method: form.dataset.id ? 'PUT' : 'POST', body: JSON.stringify(body) });
  notify('Médico salvo com sucesso.'); await renderPhysicians();
}

async function renderAppointments() {
  [state.patients, state.physicians, state.appointments] = await Promise.all([api('/api/patients'), api('/api/physicians'), api('/api/appointments')]);
  $('#content').innerHTML = `<section class="panel"><div class="panel-head"><div><h3>Agenda de consultas</h3><span class="muted-small">Ordenada por data e horário</span></div></div>${appointmentTableWithActions(state.appointments)}</section><section class="panel"><div class="panel-head"><h3 id="appointment-form-title">Agendar consulta</h3></div>${appointmentForm()}</section>`;
  bindForm('appointment-form', saveAppointment); bindTableActions('appointments');
}
function appointmentTableWithActions(items) {
  if (!items.length) return '<div class="empty">Nenhuma consulta cadastrada.</div>';
  return `<div class="table-wrap"><table><thead><tr><th>Data e horário</th><th>Paciente</th><th>Médico</th><th>Status</th><th>Observação</th><th>Ações</th></tr></thead><tbody>${items.map(a => `<tr><td>${dateText(a.appointmentDate)}<br><span class="muted-small">${escapeHtml(String(a.appointmentTime).slice(0, 5))}</span></td><td>${escapeHtml(a.patient?.name)}</td><td>${escapeHtml(a.physician?.name)}</td><td><span class="pill ${a.status === 'CANCELADA' ? 'cancel' : ''}">${escapeHtml(a.status)}</span></td><td>${escapeHtml(a.notes || '—')}</td><td class="actions"><button class="text-button" data-edit="${a.id}">Editar</button><button class="text-button danger" data-delete="${a.id}">Excluir</button></td></tr>`).join('')}</tbody></table></div>`;
}
function appointmentForm(item = {}) {
  const patients = state.patients.map(p => `<option value="${p.id}" ${item.patient?.id === p.id ? 'selected' : ''}>${escapeHtml(p.name)}</option>`).join('');
  const physicians = state.physicians.map(d => `<option value="${d.id}" ${item.physician?.id === d.id ? 'selected' : ''}>${escapeHtml(d.name)} · ${escapeHtml(d.specialty)}</option>`).join('');
  return `<form id="appointment-form" data-id="${item.id || ''}" class="form-grid"><div class="field"><label>Paciente<select name="patientId" required><option value="">Selecione</option>${patients}</select></label></div><div class="field"><label>Médico<select name="physicianId" required><option value="">Selecione</option>${physicians}</select></label></div><div class="field"><label>Data<input type="date" name="date" required value="${escapeHtml(item.appointmentDate)}"></label></div><div class="field"><label>Horário<input type="time" name="time" required value="${escapeHtml(String(item.appointmentTime || '').slice(0, 5))}"></label></div><div class="field"><label>Status<select name="status"><option ${!item.status || item.status === 'AGENDADA' ? 'selected' : ''}>AGENDADA</option><option ${item.status === 'REALIZADA' ? 'selected' : ''}>REALIZADA</option><option ${item.status === 'CANCELADA' ? 'selected' : ''}>CANCELADA</option></select></label></div><div class="field"><label>Observações<input name="notes" maxlength="500" value="${escapeHtml(item.notes)}"></label></div><div class="field full form-actions"><button type="button" class="button secondary" id="cancel-appointment">Limpar</button><button class="button primary">${item.id ? 'Salvar alterações' : 'Confirmar consulta'}</button></div></form>`;
}
async function saveAppointment(event) {
  const form = event.currentTarget; const body = Object.fromEntries(new FormData(form));
  await api(form.dataset.id ? `/api/appointments/${form.dataset.id}` : '/api/appointments', { method: form.dataset.id ? 'PUT' : 'POST', body: JSON.stringify(body) });
  notify('Consulta salva com sucesso.'); await renderAppointments();
}

function bindForm(id, save) {
  const form = $(`#${id}`); form.addEventListener('submit', async event => {
    event.preventDefault();
    try { await save(event); } catch (error) { notify(error.message); }
  });
  const kind = id.replace('-form', '');
  $(`#cancel-${kind}`).addEventListener('click', () => kind === 'patient' ? renderPatients() : kind === 'physician' ? renderPhysicians() : renderAppointments());
}
function bindTableActions(kind) {
  $('#content').addEventListener('click', async event => {
    const button = event.target.closest('[data-edit],[data-delete]'); if (!button) return;
    const collection = kind === 'patients' ? state.patients : kind === 'physicians' ? state.physicians : state.appointments;
    const item = collection.find(value => value.id === button.dataset.edit || value.id === button.dataset.delete);
    if (button.dataset.edit) {
      const formId = kind === 'patients' ? 'patient-form' : kind === 'physicians' ? 'physician-form' : 'appointment-form';
      const form = $(`#${formId}`); form.outerHTML = kind === 'patients' ? patientForm(item) : kind === 'physicians' ? physicianForm(item) : appointmentForm(item);
      const title = kind === 'patients' ? 'patient-form-title' : kind === 'physicians' ? 'physician-form-title' : 'appointment-form-title';
      $(`#${title}`).textContent = 'Editar registro'; bindForm(formId, kind === 'patients' ? savePatient : kind === 'physicians' ? savePhysician : saveAppointment); return;
    }
    if (!confirm('Deseja excluir este registro?')) return;
    const endpoint = kind === 'patients' ? 'patients' : kind === 'physicians' ? 'physicians' : 'appointments';
    try { await api(`/api/${endpoint}/${button.dataset.delete}`, { method: 'DELETE' }); notify('Registro excluído.'); await (kind === 'patients' ? renderPatients() : kind === 'physicians' ? renderPhysicians() : renderAppointments()); }
    catch (error) { notify(error.message); }
  });
}

(async function start() {
  try { const user = await api('/api/auth/me'); showApp(user); }
  catch (_) { showLogin(); }
})();

import { solicitacoesApi } from '../api/apiClient.js';
import { openProfileModal } from '../components/modals.js';
import { loadingStateHtml, renderAppShell } from '../components/shell.js';
import { refreshBadges, store } from '../state/store.js';
import { confirmDialog, escapeHtml, formatDateTime, getInitials, icon, showToast, statusBadge } from '../utils/ui.js';

export async function renderRequestsPage() {
    renderAppShell({
        pageTitle: 'Solicitações de troca',
        activeRoute: '/solicitacoes',
        contentHtml: loadingStateHtml('Carregando suas solicitações...'),
    });

    let tab = 'recebidas';
    let allSolicitacoes = [];

    const draw = () => {
        const me = store.user;
        const recebidas = allSolicitacoes.filter((s) => s.destinatarioId === me.id);
        const enviadas = allSolicitacoes.filter((s) => s.solicitanteId === me.id);
        const lista = tab === 'recebidas' ? recebidas : enviadas;

        const content = document.getElementById('page-content');
        content.innerHTML = `
            <div class="toolbar">
                <div class="tabs">
                    <button type="button" class="tab-btn ${tab === 'recebidas' ? 'active' : ''}" data-tab="recebidas">
                        Recebidas (${recebidas.length})
                    </button>
                    <button type="button" class="tab-btn ${tab === 'enviadas' ? 'active' : ''}" data-tab="enviadas">
                        Enviadas (${enviadas.length})
                    </button>
                </div>
                <a href="#/parceiros" class="btn btn-primary btn-sm">${icon('plus', 15)} Nova solicitação</a>
            </div>

            <div id="requests-list">
                ${lista.length ? `<div class="cards-grid">${lista.map((s) => {
                    const isRecebida = tab === 'recebidas';
                    const outroId = isRecebida ? s.solicitanteId : s.destinatarioId;
                    const outroNome = isRecebida ? s.solicitanteNome : s.destinatarioNome;
                    return `
                        <div class="card card-hover" style="display:flex;flex-direction:column;justify-content:space-between;gap:14px;">
                            <div>
                                <div style="display:flex;justify-content:space-between;align-items:center;gap:10px;margin-bottom:14px;">
                                    <div style="display:flex;align-items:center;gap:10px;">
                                        <div class="avatar avatar-sm">${escapeHtml(getInitials(outroNome))}</div>
                                        <div>
                                            <strong>${escapeHtml(outroNome)}</strong>
                                            <div class="form-hint">${formatDateTime(s.dataSolicitacao)}</div>
                                        </div>
                                    </div>
                                    ${statusBadge(s.status)}
                                </div>

                                <div class="match-box">
                                    <div><strong>${escapeHtml(s.solicitanteNome)} ensina:</strong> ${escapeHtml(s.habilidadeOferecida.nome)}</div>
                                    <div><strong>${escapeHtml(s.destinatarioNome)} ensina:</strong> ${escapeHtml(s.habilidadeDesejada.nome)}</div>
                                </div>
                            </div>

                            <div class="card-actions">
                                <button type="button" class="btn btn-secondary btn-sm view-req-user" data-id="${outroId}">
                                    ${icon('user', 14)} Ver perfil
                                </button>
                                ${isRecebida && s.status === 'PENDENTE' ? `
                                    <button type="button" class="btn btn-success btn-sm respond-req-btn" data-id="${s.id}" data-resp="ACEITA">
                                        ${icon('check', 14)} Aceitar
                                    </button>
                                    <button type="button" class="btn btn-danger btn-sm respond-req-btn" data-id="${s.id}" data-resp="RECUSADA">
                                        ${icon('x', 14)} Recusar
                                    </button>
                                ` : ''}
                                ${s.status === 'ACEITA' ? `
                                    <a href="#/trocas" class="btn btn-soft btn-sm">${icon('repeat', 14)} Ver troca</a>
                                ` : ''}
                            </div>
                        </div>
                    `;
                }).join('')}</div>` : `
                    <div class="empty-state">
                        <div class="empty-state-icon">${icon('inbox', 26)}</div>
                        <h3>Nenhuma solicitação ${tab === 'recebidas' ? 'recebida' : 'enviada'}</h3>
                        <p>${tab === 'recebidas'
                            ? 'Quando outros participantes quiserem aprender com você, as solicitações aparecerão aqui.'
                            : 'Encontre parceiros compatíveis e envie sua primeira proposta de troca!'}</p>
                        <a href="#/parceiros" class="btn btn-primary">Encontrar parceiros</a>
                    </div>
                `}
            </div>
        `;

        document.querySelectorAll('.tabs .tab-btn').forEach((btn) => {
            btn.addEventListener('click', () => {
                tab = btn.dataset.tab;
                draw();
            });
        });

        document.querySelectorAll('.view-req-user').forEach((btn) => {
            btn.addEventListener('click', () => openProfileModal(Number(btn.dataset.id)));
        });

        document.querySelectorAll('.respond-req-btn').forEach((btn) => {
            btn.addEventListener('click', async () => {
                const id = Number(btn.dataset.id);
                const resp = btn.dataset.resp;
                const aceitar = resp === 'ACEITA';
                const confirmed = await confirmDialog({
                    title: aceitar ? 'Aceitar solicitação' : 'Recusar solicitação',
                    message: aceitar
                        ? 'Ao aceitar, uma troca em andamento será iniciada e vocês poderão conversar pelo chat.'
                        : 'Tem certeza que deseja recusar esta solicitação?',
                    confirmText: aceitar ? 'Aceitar troca' : 'Recusar',
                    danger: !aceitar,
                });
                if (!confirmed) return;

                try {
                    await solicitacoesApi.responder(id, resp);
                    await refreshBadges();
                    showToast(
                        aceitar ? 'Solicitação aceita! Uma nova troca foi iniciada.' : 'Solicitação recusada.',
                        aceitar ? 'success' : 'info'
                    );
                    await load();
                } catch (err) {
                    showToast(err.message, 'error');
                }
            });
        });
    };

    const load = async () => {
        try {
            allSolicitacoes = await solicitacoesApi.listar('todas');
            draw();
        } catch (err) {
            document.getElementById('page-content').innerHTML = `
                <div class="alert alert-error">${icon('alert', 18)}<span>${escapeHtml(err.message)}</span></div>
            `;
        }
    };

    await load();
}

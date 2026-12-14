import { trocasApi } from '../api/apiClient.js';
import { openProfileModal, openRatingModal } from '../components/modals.js';
import { loadingStateHtml, renderAppShell } from '../components/shell.js';
import { store } from '../state/store.js';
import {
    confirmDialog,
    escapeHtml,
    formatDateTime,
    getInitials,
    icon,
    showToast,
    statusBadge,
} from '../utils/ui.js';

export async function renderTradesPage() {
    renderAppShell({
        pageTitle: 'Minhas trocas',
        activeRoute: '/trocas',
        contentHtml: loadingStateHtml('Carregando suas trocas...'),
    });

    let statusFiltro = '';
    let trocas = [];

    const draw = () => {
        const me = store.user;
        const filtradas = trocas.filter((t) => !statusFiltro || t.status === statusFiltro);

        const content = document.getElementById('page-content');
        content.innerHTML = `
            <div class="toolbar">
                <div class="tabs">
                    <button type="button" class="tab-btn ${statusFiltro === '' ? 'active' : ''}" data-status="">Todas (${trocas.length})</button>
                    <button type="button" class="tab-btn ${statusFiltro === 'EM_ANDAMENTO' ? 'active' : ''}" data-status="EM_ANDAMENTO">Em andamento</button>
                    <button type="button" class="tab-btn ${statusFiltro === 'CONCLUIDA' ? 'active' : ''}" data-status="CONCLUIDA">Concluídas</button>
                    <button type="button" class="tab-btn ${statusFiltro === 'CANCELADA' ? 'active' : ''}" data-status="CANCELADA">Canceladas</button>
                </div>
            </div>

            ${filtradas.length ? `<div class="cards-grid">${filtradas.map((t) => {
                const souSolicitante = t.solicitanteId === me.id;
                const parceiroId = souSolicitante ? t.destinatarioId : t.solicitanteId;
                const parceiroNome = souSolicitante ? t.destinatarioNome : t.solicitanteNome;
                const euEnsino = souSolicitante ? t.habilidadeSolicitante.nome : t.habilidadeDestinatario.nome;
                const euAprendo = souSolicitante ? t.habilidadeDestinatario.nome : t.habilidadeSolicitante.nome;

                return `
                    <div class="card card-hover" style="display:flex;flex-direction:column;justify-content:space-between;gap:14px;">
                        <div>
                            <div style="display:flex;justify-content:space-between;align-items:center;gap:10px;margin-bottom:14px;">
                                <div style="display:flex;align-items:center;gap:10px;">
                                    <div class="avatar avatar-sm">${escapeHtml(getInitials(parceiroNome))}</div>
                                    <div>
                                        <strong>${escapeHtml(parceiroNome)}</strong>
                                        <div class="form-hint">Troca #${t.id}</div>
                                    </div>
                                </div>
                                ${statusBadge(t.status)}
                            </div>

                            <div class="match-box" style="margin-bottom:12px;">
                                <div><strong>Você ensina:</strong> ${escapeHtml(euEnsino)}</div>
                                <div><strong>Você aprende:</strong> ${escapeHtml(euAprendo)}</div>
                            </div>

                            <div class="form-hint">Iniciada em: ${formatDateTime(t.dataInicio)}</div>
                            ${t.dataConclusao ? `<div class="form-hint">Finalizada em: ${formatDateTime(t.dataConclusao)}</div>` : ''}
                        </div>

                        <div class="card-actions">
                            <button type="button" class="btn btn-secondary btn-sm view-trade-user" data-id="${parceiroId}">
                                ${icon('user', 14)} Perfil
                            </button>
                            <a href="#/mensagens?parceiro=${parceiroId}" class="btn btn-soft btn-sm">
                                ${icon('message', 14)} Chat
                            </a>
                            ${t.status === 'EM_ANDAMENTO' ? `
                                <button type="button" class="btn btn-primary btn-sm trade-status-btn" data-id="${t.id}" data-status="CONCLUIDA">
                                    ${icon('check', 14)} Concluir troca
                                </button>
                                <button type="button" class="btn btn-danger btn-sm trade-status-btn" data-id="${t.id}" data-status="CANCELADA">
                                    ${icon('x', 14)} Cancelar
                                </button>
                            ` : ''}
                            ${t.status === 'CONCLUIDA' && !t.jaAvaliadaPeloUsuario ? `
                                <button type="button" class="btn btn-primary btn-sm rate-trade-btn" data-id="${t.id}">
                                    ${icon('star', 14)} Avaliar
                                </button>
                            ` : ''}
                            ${t.status === 'CONCLUIDA' && t.jaAvaliadaPeloUsuario ? `
                                <span class="badge badge-success">${icon('check', 12)} Avaliada</span>
                            ` : ''}
                        </div>
                    </div>
                `;
            }).join('')}</div>` : `
                <div class="empty-state">
                    <div class="empty-state-icon">${icon('repeat', 26)}</div>
                    <h3>Nenhuma troca encontrada</h3>
                    <p>Quando uma solicitação de troca for aceita, ela aparecerá aqui para vocês acompanharem e concluírem juntos.</p>
                    <a href="#/solicitacoes" class="btn btn-primary">Ver solicitações</a>
                </div>
            `}
        `;

        document.querySelectorAll('.tabs .tab-btn').forEach((btn) => {
            btn.addEventListener('click', () => {
                statusFiltro = btn.dataset.status;
                draw();
            });
        });

        document.querySelectorAll('.view-trade-user').forEach((btn) => {
            btn.addEventListener('click', () => openProfileModal(Number(btn.dataset.id)));
        });

        document.querySelectorAll('.trade-status-btn').forEach((btn) => {
            btn.addEventListener('click', async () => {
                const id = Number(btn.dataset.id);
                const novoStatus = btn.dataset.status;
                const concluir = novoStatus === 'CONCLUIDA';
                const ok = await confirmDialog({
                    title: concluir ? 'Concluir troca' : 'Cancelar troca',
                    message: concluir
                        ? 'Confirmar conclusão desta troca? Após concluir, ambos poderão avaliar a experiência.'
                        : 'Deseja realmente cancelar esta troca? Essa ação não poderá ser desfeita.',
                    confirmText: concluir ? 'Concluir troca' : 'Cancelar troca',
                    danger: !concluir,
                });
                if (!ok) return;

                try {
                    await trocasApi.atualizarStatus(id, novoStatus);
                    showToast(concluir ? 'Troca concluída com sucesso! Você já pode avaliá-la.' : 'Troca cancelada.', concluir ? 'success' : 'info');
                    await load();
                } catch (err) {
                    showToast(err.message, 'error');
                }
            });
        });

        document.querySelectorAll('.rate-trade-btn').forEach((btn) => {
            btn.addEventListener('click', () => {
                const id = Number(btn.dataset.id);
                const troca = trocas.find((t) => t.id === id);
                if (troca) {
                    openRatingModal(troca, { onSuccess: load });
                }
            });
        });
    };

    const load = async () => {
        try {
            trocas = await trocasApi.listar();
            draw();
        } catch (err) {
            document.getElementById('page-content').innerHTML = `
                <div class="alert alert-error">${icon('alert', 18)}<span>${escapeHtml(err.message)}</span></div>
            `;
        }
    };

    await load();
}

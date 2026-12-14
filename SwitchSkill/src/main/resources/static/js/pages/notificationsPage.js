import { notificacoesApi } from '../api/apiClient.js';
import { loadingStateHtml, renderAppShell } from '../components/shell.js';
import { refreshBadges } from '../state/store.js';
import { escapeHtml, formatDateTime, icon, showToast } from '../utils/ui.js';

export async function renderNotificationsPage() {
    renderAppShell({
        pageTitle: 'Notificações',
        activeRoute: '/notificacoes',
        contentHtml: loadingStateHtml('Carregando notificações...'),
    });

    let filtro = 'todas';
    let lista = [];

    const destinoPorTipo = (tipo) => {
        if (tipo === 'MENSAGEM') return '#/mensagens';
        if (tipo === 'AVALIACAO') return '#/perfil';
        return '#/solicitacoes';
    };

    const draw = () => {
        const naoLidasCount = lista.filter((n) => !n.lida).length;
        const exibidas = filtro === 'nao-lidas' ? lista.filter((n) => !n.lida) : lista;

        const content = document.getElementById('page-content');
        content.innerHTML = `
            <div class="toolbar">
                <div class="tabs">
                    <button type="button" class="tab-btn ${filtro === 'todas' ? 'active' : ''}" data-filter="todas">
                        Todas (${lista.length})
                    </button>
                    <button type="button" class="tab-btn ${filtro === 'nao-lidas' ? 'active' : ''}" data-filter="nao-lidas">
                        Não lidas (${naoLidasCount})
                    </button>
                </div>
                ${naoLidasCount > 0 ? `
                    <button type="button" class="btn btn-secondary btn-sm" id="mark-all-read-btn">
                        ${icon('check', 15)} Marcar todas como lidas
                    </button>
                ` : ''}
            </div>

            ${exibidas.length ? exibidas.map((n) => `
                <div class="notif-item ${n.lida ? '' : 'unread'}">
                    <div>
                        <div style="display:flex;align-items:center;gap:8px;flex-wrap:wrap;margin-bottom:5px;">
                            <span class="badge ${n.tipo === 'AVALIACAO' ? 'badge-warning' : n.tipo === 'MENSAGEM' ? 'badge-blue' : 'badge-purple'}">${escapeHtml(n.tipo)}</span>
                            <span class="form-hint">${formatDateTime(n.dataEnvio)}</span>
                            ${!n.lida ? '<span class="badge badge-match">Nova</span>' : ''}
                        </div>
                        <p style="font-size:0.95rem;">${escapeHtml(n.mensagem)}</p>
                    </div>
                    <div style="display:flex;gap:8px;flex-wrap:wrap;align-items:center;">
                        <a href="${destinoPorTipo(n.tipo)}" class="btn btn-soft btn-sm">Abrir</a>
                        ${!n.lida ? `
                            <button type="button" class="btn btn-secondary btn-sm mark-one-read" data-id="${n.id}">
                                Marcar como lida
                            </button>
                        ` : ''}
                    </div>
                </div>
            `).join('') : `
                <div class="empty-state">
                    <div class="empty-state-icon">${icon('bell', 26)}</div>
                    <h3>Tudo em dia por aqui!</h3>
                    <p>${filtro === 'nao-lidas'
                        ? 'Você não possui notificações não lidas no momento.'
                        : 'Quando houver solicitações, mensagens, conclusões de trocas ou avaliações, você será avisado aqui.'}</p>
                </div>
            `}
        `;

        document.querySelectorAll('.tabs .tab-btn').forEach((btn) => {
            btn.addEventListener('click', () => {
                filtro = btn.dataset.filter;
                draw();
            });
        });

        document.getElementById('mark-all-read-btn')?.addEventListener('click', async () => {
            try {
                await notificacoesApi.marcarTodasLidas();
                await refreshBadges();
                showToast('Todas as notificações foram marcadas como lidas.', 'success');
                await load();
            } catch (err) {
                showToast(err.message, 'error');
            }
        });

        document.querySelectorAll('.mark-one-read').forEach((btn) => {
            btn.addEventListener('click', async () => {
                const id = Number(btn.dataset.id);
                try {
                    await notificacoesApi.marcarLida(id);
                    await refreshBadges();
                    showToast('Notificação marcada como lida.', 'success');
                    await load();
                } catch (err) {
                    showToast(err.message, 'error');
                }
            });
        });
    };

    const load = async () => {
        try {
            lista = await notificacoesApi.listar();
            draw();
        } catch (err) {
            document.getElementById('page-content').innerHTML = `
                <div class="alert alert-error">${icon('alert', 18)}<span>${escapeHtml(err.message)}</span></div>
            `;
        }
    };

    await load();
}

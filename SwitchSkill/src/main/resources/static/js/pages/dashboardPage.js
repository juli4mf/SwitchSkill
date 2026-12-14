import { notificacoesApi, usuariosApi } from '../api/apiClient.js';
import { loadingStateHtml, renderAppShell } from '../components/shell.js';
import { refreshBadges, store, updateCurrentUser } from '../state/store.js';
import { escapeHtml, formatDateTime, icon, showToast } from '../utils/ui.js';

export async function renderDashboardPage() {
    renderAppShell({
        pageTitle: 'Início',
        activeRoute: '/dashboard',
        contentHtml: loadingStateHtml('Carregando seu painel personalizado...'),
    });

    try {
        const dash = await usuariosApi.dashboard();
        if (dash.usuario) {
            updateCurrentUser(dash.usuario);
        }
        const user = dash.usuario || store.user;
        const offered = user?.habilidadesOferecidas || [];
        const wanted = user?.habilidadesDesejadas || [];
        const recentes = dash.notificacoesRecentes || [];

        const content = document.getElementById('page-content');
        content.innerHTML = `
            <div class="page-hero">
                <div>
                    <h2>Olá, ${escapeHtml(user?.nome || '')}!</h2>
                    <p>Você tem <strong>${dash.parceirosCompativeis ?? 0}</strong> parceiro(s) compatível(is) com suas habilidades e <strong>${dash.solicitacoesRecebidasPendentes ?? 0}</strong> solicitação(ões) pendente(s).</p>
                </div>
                <div style="display:flex;gap:10px;flex-wrap:wrap;">
                    <a href="#/parceiros" class="btn btn-white">${icon('sparkles', 17)} Ver parceiros</a>
                    <a href="#/habilidades" class="btn btn-soft" style="background:rgba(255,255,255,0.18);color:#fff;">${icon('book', 17)} Habilidades</a>
                </div>
            </div>

            <div class="kpi-grid">
                <div class="kpi-card">
                    <div class="kpi-icon">${icon('book', 22)}</div>
                    <div>
                        <div class="kpi-value">${dash.habilidadesOferecidas ?? 0}</div>
                        <div class="kpi-label">Habilidades oferecidas</div>
                    </div>
                </div>
                <div class="kpi-card">
                    <div class="kpi-icon">${icon('sparkles', 22)}</div>
                    <div>
                        <div class="kpi-value">${dash.habilidadesDesejadas ?? 0}</div>
                        <div class="kpi-label">Habilidades desejadas</div>
                    </div>
                </div>
                <div class="kpi-card">
                    <div class="kpi-icon">${icon('inbox', 22)}</div>
                    <div>
                        <div class="kpi-value">${dash.solicitacoesRecebidas ?? 0}</div>
                        <div class="kpi-label">Solicitações recebidas</div>
                    </div>
                </div>
                <div class="kpi-card">
                    <div class="kpi-icon">${icon('send', 22)}</div>
                    <div>
                        <div class="kpi-value">${dash.solicitacoesEnviadas ?? 0}</div>
                        <div class="kpi-label">Solicitações enviadas</div>
                    </div>
                </div>
                <div class="kpi-card">
                    <div class="kpi-icon">${icon('repeat', 22)}</div>
                    <div>
                        <div class="kpi-value">${dash.trocasEmAndamento ?? 0}</div>
                        <div class="kpi-label">Trocas em andamento</div>
                    </div>
                </div>
                <div class="kpi-card">
                    <div class="kpi-icon">${icon('check', 22)}</div>
                    <div>
                        <div class="kpi-value">${dash.trocasConcluidas ?? 0}</div>
                        <div class="kpi-label">Trocas concluídas</div>
                    </div>
                </div>
            </div>

            <div class="grid-2" style="margin-bottom:24px;">
                <div class="card">
                    <div class="card-header">
                        <h3 class="card-title">Resumo das suas habilidades</h3>
                        <a href="#/habilidades" class="btn btn-soft btn-sm">Gerenciar</a>
                    </div>
                    <div style="margin-bottom:16px;">
                        <p class="form-label" style="margin-bottom:8px;">O que você oferece para ensinar:</p>
                        <div class="skill-tags">
                            ${offered.length
                                ? offered.map((h) => `<span class="skill-tag skill-tag-offer">${escapeHtml(h.nome)} · ${escapeHtml(h.nivel)}</span>`).join('')
                                : '<span class="form-hint">Você ainda não adicionou habilidades que sabe ensinar.</span>'}
                        </div>
                    </div>
                    <div>
                        <p class="form-label" style="margin-bottom:8px;">O que você deseja aprender:</p>
                        <div class="skill-tags">
                            ${wanted.length
                                ? wanted.map((h) => `<span class="skill-tag skill-tag-want">${escapeHtml(h.nome)} · ${escapeHtml(h.nivel)}</span>`).join('')
                                : '<span class="form-hint">Você ainda não adicionou habilidades que deseja aprender.</span>'}
                        </div>
                    </div>
                </div>

                <div class="card">
                    <div class="card-header">
                        <h3 class="card-title">Atalhos rápidos</h3>
                    </div>
                    <div class="grid-2" style="gap:12px;">
                        <a href="#/parceiros" class="card card-hover" style="padding:14px;">
                            <div style="display:flex;align-items:center;gap:10px;font-weight:600;">
                                ${icon('sparkles', 18)} Encontrar parceiros
                            </div>
                            <p class="form-hint" style="margin-top:4px;">Veja matches compatíveis</p>
                        </a>
                        <a href="#/solicitacoes" class="card card-hover" style="padding:14px;">
                            <div style="display:flex;align-items:center;gap:10px;font-weight:600;">
                                ${icon('inbox', 18)} Solicitações
                            </div>
                            <p class="form-hint" style="margin-top:4px;">${dash.solicitacoesRecebidasPendentes ?? 0} pendente(s)</p>
                        </a>
                        <a href="#/mensagens" class="card card-hover" style="padding:14px;">
                            <div style="display:flex;align-items:center;gap:10px;font-weight:600;">
                                ${icon('message', 18)} Mensagens
                            </div>
                            <p class="form-hint" style="margin-top:4px;">${dash.mensagensNaoLidas ?? 0} não lida(s)</p>
                        </a>
                        <a href="#/perfil" class="card card-hover" style="padding:14px;">
                            <div style="display:flex;align-items:center;gap:10px;font-weight:600;">
                                ${icon('user', 18)} Meu perfil
                            </div>
                            <p class="form-hint" style="margin-top:4px;">Reputação: ${user?.reputacaoMedia ? user.reputacaoMedia.toFixed(1) : '—'}</p>
                        </a>
                    </div>
                </div>
            </div>

            <div class="card">
                <div class="card-header">
                    <h3 class="card-title">Notificações recentes</h3>
                    <a href="#/notificacoes" class="btn btn-soft btn-sm">Ver todas</a>
                </div>
                <div id="dash-notifs">
                    ${recentes.length ? recentes.map((n) => `
                        <div class="notif-item ${n.lida ? '' : 'unread'}">
                            <div>
                                <div style="display:flex;align-items:center;gap:8px;margin-bottom:4px;">
                                    <span class="badge ${n.tipo === 'AVALIACAO' ? 'badge-warning' : n.tipo === 'MENSAGEM' ? 'badge-blue' : 'badge-purple'}">${escapeHtml(n.tipo)}</span>
                                    <span class="form-hint">${formatDateTime(n.dataEnvio)}</span>
                                </div>
                                <p style="font-size:0.93rem;">${escapeHtml(n.mensagem)}</p>
                            </div>
                            ${n.lida ? `<span class="badge badge-neutral">Lida</span>` : `
                                <button type="button" class="btn btn-secondary btn-sm dash-mark-read" data-id="${n.id}">Marcar como lida</button>
                            `}
                        </div>
                    `).join('') : '<p class="form-hint">Nenhuma notificação recente.</p>'}
                </div>
            </div>
        `;

        document.querySelectorAll('.dash-mark-read').forEach((btn) => {
            btn.addEventListener('click', async () => {
                const id = Number(btn.dataset.id);
                try {
                    await notificacoesApi.marcarLida(id);
                    await refreshBadges();
                    showToast('Notificação marcada como lida.', 'success');
                    renderDashboardPage();
                } catch (err) {
                    showToast(err.message, 'error');
                }
            });
        });
    } catch (err) {
        document.getElementById('page-content').innerHTML = `
            <div class="alert alert-error">${icon('alert', 18)}<span>${escapeHtml(err.message)}</span></div>
        `;
    }
}

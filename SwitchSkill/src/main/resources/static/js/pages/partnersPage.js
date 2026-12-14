import { habilidadesApi, recomendacoesApi, usuariosApi } from '../api/apiClient.js';
import { openProfileModal, openSwapRequestModal } from '../components/modals.js';
import { loadingStateHtml, renderAppShell } from '../components/shell.js';
import { escapeHtml, getInitials, icon } from '../utils/ui.js';

export async function renderPartnersPage() {
    renderAppShell({
        pageTitle: 'Encontrar parceiros',
        activeRoute: '/parceiros',
        contentHtml: loadingStateHtml('Calculando compatibilidades e carregando comunidade...'),
    });

    let activeTab = 'recomendados';
    let termo = '';
    let habilidadeId = '';
    let apenasCompativeis = false;
    let recomendacoes = [];
    let allSkills = [];

    const renderUserCard = (u, matchInfo = null) => {
        const offered = (u.habilidadesOferecidas || []).map((h) => `<span class="skill-tag skill-tag-offer">${escapeHtml(h.nome)}</span>`).join('');
        const wanted = (u.habilidadesDesejadas || []).map((h) => `<span class="skill-tag skill-tag-want">${escapeHtml(h.nome)}</span>`).join('');

        return `
            <div class="card card-hover user-card">
                <div>
                    <div class="user-card-top" style="margin-bottom:12px;">
                        <div class="user-identity">
                            <div class="avatar">${escapeHtml(getInitials(u.nome))}</div>
                            <div>
                                <h3 style="font-size:1.08rem;">${escapeHtml(u.nome)}</h3>
                                <span class="rating-stars" style="font-size:0.83rem;">
                                    ${icon('star', 13)} ${u.reputacaoMedia > 0 ? u.reputacaoMedia.toFixed(1) : 'Sem notas'} (${u.totalAvaliacoes})
                                </span>
                            </div>
                        </div>
                        ${(matchInfo || u.compativel) ? `<span class="badge badge-match">${icon('sparkles', 12)} Match</span>` : ''}
                    </div>

                    <p class="user-desc" style="margin-bottom:14px;">${escapeHtml(u.descricao || 'Sem descrição pessoal informada.')}</p>

                    ${matchInfo ? `
                        <div class="match-box" style="margin-bottom:14px;">
                            <div><strong>Você ensina:</strong> ${matchInfo.voceEnsina.map((h) => escapeHtml(h.nome)).join(', ')}</div>
                            <div><strong>Você aprende:</strong> ${matchInfo.voceAprende.map((h) => escapeHtml(h.nome)).join(', ')}</div>
                        </div>
                    ` : ''}

                    <div style="margin-bottom:10px;">
                        <div class="form-hint" style="margin-bottom:5px;">Oferece ensinar</div>
                        <div class="skill-tags">${offered || '<span class="form-hint">Nenhuma</span>'}</div>
                    </div>

                    <div>
                        <div class="form-hint" style="margin-bottom:5px;">Deseja aprender</div>
                        <div class="skill-tags">${wanted || '<span class="form-hint">Nenhuma</span>'}</div>
                    </div>
                </div>

                <div class="card-actions">
                    <button type="button" class="btn btn-secondary btn-sm view-profile-btn" data-id="${u.id}">
                        ${icon('user', 15)} Ver perfil
                    </button>
                    <button type="button" class="btn btn-primary btn-sm request-swap-btn"
                        data-id="${u.id}"
                        data-offer="${matchInfo?.voceEnsina?.[0]?.id || ''}"
                        data-want="${matchInfo?.voceAprende?.[0]?.id || ''}">
                        ${icon('repeat', 15)} Solicitar troca
                    </button>
                </div>
            </div>
        `;
    };

    const bindCardEvents = (container, userMap) => {
        container.querySelectorAll('.view-profile-btn').forEach((btn) => {
            btn.addEventListener('click', () => {
                openProfileModal(Number(btn.dataset.id));
            });
        });

        container.querySelectorAll('.request-swap-btn').forEach((btn) => {
            btn.addEventListener('click', () => {
                const partner = userMap.get(Number(btn.dataset.id));
                if (!partner) return;
                openSwapRequestModal(partner, {
                    defaultOfferId: btn.dataset.offer || null,
                    defaultWantId: btn.dataset.want || null,
                });
            });
        });
    };

    const loadDiscover = async () => {
        const panel = document.getElementById('partners-tab-body');
        if (!panel) return;
        panel.innerHTML = loadingStateHtml('Pesquisando usuários...');

        try {
            const usuarios = await usuariosApi.pesquisar({ termo, habilidadeId, apenasCompativeis });
            const map = new Map(usuarios.map((u) => [u.id, u]));

            if (!usuarios.length) {
                panel.innerHTML = `
                    <div class="empty-state">
                        <div class="empty-state-icon">${icon('users', 26)}</div>
                        <h3>Nenhum usuário encontrado</h3>
                        <p>Tente pesquisar por outro nome ou remover o filtro de habilidade.</p>
                    </div>
                `;
                return;
            }

            panel.innerHTML = `<div class="cards-grid">${usuarios.map((u) => renderUserCard(u)).join('')}</div>`;
            bindCardEvents(panel, map);
        } catch (err) {
            panel.innerHTML = `<div class="alert alert-error">${escapeHtml(err.message)}</div>`;
        }
    };

    const renderRecommendations = () => {
        const panel = document.getElementById('partners-tab-body');
        if (!panel) return;

        if (!recomendacoes.length) {
            panel.innerHTML = `
                <div class="empty-state">
                    <div class="empty-state-icon">${icon('sparkles', 26)}</div>
                    <h3>Ainda não encontramos um match perfeito</h3>
                    <p>Adicione mais habilidades que você sabe ensinar e que deseja aprender para que o sistema encontre parceiros compatíveis.</p>
                    <div style="display:flex;gap:10px;justify-content:center;flex-wrap:wrap;">
                        <a href="#/habilidades" class="btn btn-primary">Adicionar habilidades</a>
                        <button type="button" class="btn btn-secondary" id="switch-to-discover">Explorar todos os usuários</button>
                    </div>
                </div>
            `;
            document.getElementById('switch-to-discover')?.addEventListener('click', () => {
                activeTab = 'descobrir';
                drawShell();
            });
            return;
        }

        const map = new Map(recomendacoes.map((r) => [r.parceiro.id, r.parceiro]));
        panel.innerHTML = `<div class="cards-grid">${recomendacoes.map((r) => renderUserCard(r.parceiro, r)).join('')}</div>`;
        bindCardEvents(panel, map);
    };

    const drawShell = () => {
        const content = document.getElementById('page-content');
        content.innerHTML = `
            <div class="toolbar">
                <div class="tabs">
                    <button type="button" class="tab-btn ${activeTab === 'recomendados' ? 'active' : ''}" data-tab="recomendados">
                        ${icon('sparkles', 15)} Recomendados (${recomendacoes.length})
                    </button>
                    <button type="button" class="tab-btn ${activeTab === 'descobrir' ? 'active' : ''}" data-tab="descobrir">
                        ${icon('users', 15)} Pesquisar usuários
                    </button>
                </div>
            </div>

            ${activeTab === 'descobrir' ? `
                <div class="card" style="margin-bottom:20px;padding:16px;">
                    <div style="display:flex;flex-wrap:wrap;gap:12px;align-items:center;">
                        <div class="search-box" style="min-width:220px;">
                            ${icon('search', 18)}
                            <input type="search" class="form-control" id="partner-search-input" placeholder="Buscar por nome ou habilidade..." value="${escapeHtml(termo)}">
                        </div>
                        <select class="form-control" id="partner-skill-filter" style="max-width:260px;">
                            <option value="">Filtrar por habilidade oferecida</option>
                            ${allSkills.map((h) => `<option value="${h.id}" ${String(habilidadeId) === String(h.id) ? 'selected' : ''}>${escapeHtml(h.nome)} (${escapeHtml(h.categoria)})</option>`).join('')}
                        </select>
                        <label style="display:inline-flex;align-items:center;gap:8px;font-size:0.9rem;cursor:pointer;">
                            <input type="checkbox" id="partner-compat-check" ${apenasCompativeis ? 'checked' : ''}>
                            Apenas compatíveis
                        </label>
                    </div>
                </div>
            ` : ''}

            <div id="partners-tab-body"></div>
        `;

        document.querySelectorAll('.tabs .tab-btn').forEach((btn) => {
            btn.addEventListener('click', () => {
                activeTab = btn.dataset.tab;
                drawShell();
            });
        });

        if (activeTab === 'recomendados') {
            renderRecommendations();
        } else {
            let debounceTimer = null;
            document.getElementById('partner-search-input')?.addEventListener('input', (e) => {
                termo = e.target.value;
                clearTimeout(debounceTimer);
                debounceTimer = setTimeout(loadDiscover, 240);
            });
            document.getElementById('partner-skill-filter')?.addEventListener('change', (e) => {
                habilidadeId = e.target.value;
                loadDiscover();
            });
            document.getElementById('partner-compat-check')?.addEventListener('change', (e) => {
                apenasCompativeis = e.target.checked;
                loadDiscover();
            });
            loadDiscover();
        }
    };

    try {
        [recomendacoes, allSkills] = await Promise.all([
            recomendacoesApi.listar(),
            habilidadesApi.listar(),
        ]);
        drawShell();
    } catch (err) {
        document.getElementById('page-content').innerHTML = `
            <div class="alert alert-error">${icon('alert', 18)}<span>${escapeHtml(err.message)}</span></div>
        `;
    }
}

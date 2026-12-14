import { authApi, habilidadesApi, usuariosApi } from '../api/apiClient.js';
import { openCreateSkillModal } from '../components/modals.js';
import { loadingStateHtml, renderAppShell } from '../components/shell.js';
import { store, updateCurrentUser } from '../state/store.js';
import { escapeHtml, icon, showToast } from '../utils/ui.js';

export async function renderSkillsPage() {
    renderAppShell({
        pageTitle: 'Habilidades',
        activeRoute: '/habilidades',
        contentHtml: loadingStateHtml('Carregando catálogo de habilidades...'),
    });

    let termo = '';
    let categoriaSelecionada = '';
    let allSkills = [];
    let categorias = [];

    const drawGrid = () => {
        const me = store.user;
        const offeredIds = new Set((me?.habilidadesOferecidas || []).map((h) => h.id));
        const wantedIds = new Set((me?.habilidadesDesejadas || []).map((h) => h.id));

        const filtered = allSkills.filter((h) => {
            const matchTerm = !termo
                || h.nome.toLowerCase().includes(termo.toLowerCase())
                || h.categoria.toLowerCase().includes(termo.toLowerCase());
            const matchCat = !categoriaSelecionada || h.categoria.toLowerCase() === categoriaSelecionada.toLowerCase();
            return matchTerm && matchCat;
        });

        const grid = document.getElementById('skills-catalog-grid');
        if (!grid) return;

        if (!filtered.length) {
            grid.innerHTML = `
                <div class="empty-state" style="grid-column:1/-1;">
                    <div class="empty-state-icon">${icon('book', 26)}</div>
                    <h3>Nenhuma habilidade encontrada</h3>
                    <p>Não encontramos habilidades para o filtro atual. Você pode limpar a busca ou cadastrar uma nova habilidade no catálogo.</p>
                    <button type="button" class="btn btn-primary" id="empty-create-skill">${icon('plus', 16)} Cadastrar habilidade</button>
                </div>
            `;
            document.getElementById('empty-create-skill')?.addEventListener('click', () => {
                openCreateSkillModal({ onCreated: reload });
            });
            return;
        }

        grid.innerHTML = filtered.map((h) => {
            const isOffer = offeredIds.has(h.id);
            const isWant = wantedIds.has(h.id);
            return `
                <div class="card card-hover" style="display:flex;flex-direction:column;justify-content:space-between;gap:14px;">
                    <div>
                        <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;margin-bottom:10px;">
                            <span class="badge badge-purple">${escapeHtml(h.categoria)}</span>
                            <span class="badge badge-neutral">${escapeHtml(h.nivel)}</span>
                        </div>
                        <h3 style="font-size:1.12rem;margin-bottom:6px;">${escapeHtml(h.nome)}</h3>
                        <p class="form-hint">${h.totalOferecem ?? 0} ensinam · ${h.totalDesejam ?? 0} querem aprender</p>
                    </div>
                    <div class="card-actions">
                        <button type="button"
                            class="btn btn-sm ${isOffer ? 'btn-success' : 'btn-soft'} toggle-user-skill"
                            data-id="${h.id}" data-tipo="OFERECE" data-active="${isOffer}">
                            ${isOffer ? `${icon('check', 14)} Já ensino` : `${icon('plus', 14)} Quero ensinar`}
                        </button>
                        <button type="button"
                            class="btn btn-sm ${isWant ? 'btn-primary' : 'btn-secondary'} toggle-user-skill"
                            data-id="${h.id}" data-tipo="DESEJA_APRENDER" data-active="${isWant}">
                            ${isWant ? `${icon('check', 14)} Quero aprender` : `${icon('plus', 14)} Quero aprender`}
                        </button>
                    </div>
                </div>
            `;
        }).join('');

        grid.querySelectorAll('.toggle-user-skill').forEach((btn) => {
            btn.addEventListener('click', async () => {
                const habilidadeId = Number(btn.dataset.id);
                const tipo = btn.dataset.tipo;
                const active = btn.dataset.active === 'true';
                btn.disabled = true;

                try {
                    const updated = active
                        ? await usuariosApi.removerHabilidade(habilidadeId, tipo)
                        : await usuariosApi.adicionarHabilidade(habilidadeId, tipo);
                    updateCurrentUser(updated);
                    showToast(
                        active ? 'Habilidade removida do seu perfil.' : 'Habilidade adicionada ao seu perfil!',
                        active ? 'info' : 'success'
                    );
                    await reload(false);
                } catch (err) {
                    showToast(err.message, 'error');
                    btn.disabled = false;
                }
            });
        });
    };

    const reload = async (rebuildLayout = true) => {
        try {
            const [skills, cats, me] = await Promise.all([
                habilidadesApi.listar(),
                habilidadesApi.categorias(),
                authApi.me(),
            ]);
            allSkills = skills;
            categorias = cats;
            updateCurrentUser(me);

            if (rebuildLayout) {
                const content = document.getElementById('page-content');
                content.innerHTML = `
                    <div class="toolbar">
                        <div class="search-box">
                            ${icon('search', 18)}
                            <input type="search" class="form-control" id="skills-search-input" placeholder="Pesquisar habilidade por nome ou categoria..." value="${escapeHtml(termo)}">
                        </div>
                        <button type="button" class="btn btn-primary" id="new-skill-btn">
                            ${icon('plus', 17)} Nova habilidade
                        </button>
                    </div>

                    <div class="chips-row" id="skills-category-chips">
                        <button type="button" class="chip ${categoriaSelecionada === '' ? 'active' : ''}" data-cat="">Todas as categorias</button>
                        ${categorias.map((c) => `
                            <button type="button" class="chip ${categoriaSelecionada === c ? 'active' : ''}" data-cat="${escapeHtml(c)}">${escapeHtml(c)}</button>
                        `).join('')}
                    </div>

                    <div class="cards-grid" id="skills-catalog-grid"></div>
                `;

                document.getElementById('skills-search-input')?.addEventListener('input', (e) => {
                    termo = e.target.value;
                    drawGrid();
                });

                document.getElementById('new-skill-btn')?.addEventListener('click', () => {
                    openCreateSkillModal({ onCreated: () => reload(true) });
                });

                document.querySelectorAll('#skills-category-chips .chip').forEach((chip) => {
                    chip.addEventListener('click', () => {
                        categoriaSelecionada = chip.dataset.cat;
                        document.querySelectorAll('#skills-category-chips .chip').forEach((c) => c.classList.remove('active'));
                        chip.classList.add('active');
                        drawGrid();
                    });
                });
            }

            drawGrid();
        } catch (err) {
            document.getElementById('page-content').innerHTML = `
                <div class="alert alert-error">${icon('alert', 18)}<span>${escapeHtml(err.message)}</span></div>
            `;
        }
    };

    await reload(true);
}

import {
    authApi,
    avaliacoesApi,
    habilidadesApi,
    trocasApi,
    usuariosApi,
} from '../api/apiClient.js';
import { loadingStateHtml, renderAppShell } from '../components/shell.js';
import { store, updateCurrentUser } from '../state/store.js';
import {
    confirmDialog,
    escapeHtml,
    formatDate,
    getInitials,
    icon,
    showToast,
    statusBadge,
} from '../utils/ui.js';

export async function renderProfilePage() {
    renderAppShell({
        pageTitle: 'Meu perfil',
        activeRoute: '/perfil',
        contentHtml: loadingStateHtml('Carregando seu perfil...'),
    });

    try {
        const me = await authApi.me();
        updateCurrentUser(me);

        const [todasHabilidades, trocas, avaliacoes] = await Promise.all([
            habilidadesApi.listar(),
            trocasApi.listar(),
            avaliacoesApi.porUsuario(me.id),
        ]);

        const availableToOffer = todasHabilidades.filter(
            (h) => !me.habilidadesOferecidas.some((mine) => mine.id === h.id)
        );
        const availableToWant = todasHabilidades.filter(
            (h) => !me.habilidadesDesejadas.some((mine) => mine.id === h.id)
        );

        const content = document.getElementById('page-content');
        content.innerHTML = `
            <div class="card" style="margin-bottom:22px;">
                <div style="display:flex;align-items:center;justify-content:space-between;flex-wrap:wrap;gap:16px;">
                    <div style="display:flex;align-items:center;gap:16px;flex-wrap:wrap;">
                        <div class="avatar avatar-lg">${escapeHtml(getInitials(me.nome))}</div>
                        <div>
                            <h2 style="font-size:1.45rem;">${escapeHtml(me.nome)}</h2>
                            <p style="color:var(--text-secondary);font-size:0.92rem;">${escapeHtml(me.email)}</p>
                            <div style="display:flex;gap:14px;flex-wrap:wrap;margin-top:6px;font-size:0.86rem;">
                                <span class="rating-stars">${icon('star', 15)} ${me.reputacaoMedia > 0 ? me.reputacaoMedia.toFixed(1) : 'Sem notas'} (${me.totalAvaliacoes} avaliações)</span>
                                <span class="form-hint">Cadastrado em ${formatDate(me.dataCadastro)}</span>
                            </div>
                        </div>
                    </div>
                    <a href="#/configuracoes" class="btn btn-secondary btn-sm">${icon('settings', 15)} Segurança & Tema</a>
                </div>
            </div>

            <div class="grid-2" style="margin-bottom:22px;">
                <div class="card">
                    <div class="card-header">
                        <h3 class="card-title">Editar dados pessoais</h3>
                    </div>
                    <form id="profile-edit-form">
                        <div id="profile-edit-alert"></div>
                        <div class="form-group">
                            <label class="form-label" for="prof-name">Nome</label>
                            <input type="text" class="form-control" id="prof-name" value="${escapeHtml(me.nome)}" required>
                        </div>
                        <div class="form-group">
                            <label class="form-label" for="prof-email">E-mail (somente leitura)</label>
                            <input type="email" class="form-control" id="prof-email" value="${escapeHtml(me.email)}" disabled>
                        </div>
                        <div class="form-group">
                            <label class="form-label" for="prof-desc">Descrição pessoal</label>
                            <textarea class="form-control" id="prof-desc" placeholder="Descreva o que você gosta de ensinar e aprender...">${escapeHtml(me.descricao || '')}</textarea>
                        </div>
                        <button type="submit" class="btn btn-primary" id="prof-save-btn">Salvar alterações</button>
                    </form>
                </div>

                <div class="card">
                    <div class="card-header">
                        <h3 class="card-title">Minhas habilidades</h3>
                        <a href="#/habilidades" class="btn btn-soft btn-sm">Explorar catálogo</a>
                    </div>

                    <div style="margin-bottom:20px;">
                        <label class="form-label" style="display:block;margin-bottom:8px;">Habilidades que sei ensinar</label>
                        <div class="skill-tags" style="margin-bottom:10px;">
                            ${me.habilidadesOferecidas.length
                                ? me.habilidadesOferecidas.map((h) => `
                                    <span class="skill-tag skill-tag-offer">
                                        ${escapeHtml(h.nome)}
                                        <button type="button" class="skill-tag-remove remove-skill-btn" data-id="${h.id}" data-tipo="OFERECE" data-nome="${escapeHtml(h.nome)}" title="Remover">×</button>
                                    </span>
                                `).join('')
                                : '<span class="form-hint">Nenhuma habilidade adicionada ainda.</span>'}
                        </div>
                        <form class="add-skill-inline" data-tipo="OFERECE" style="display:flex;gap:8px;">
                            <select class="form-control" name="habilidadeId" ${availableToOffer.length ? '' : 'disabled'}>
                                ${availableToOffer.length
                                    ? availableToOffer.map((h) => `<option value="${h.id}">${escapeHtml(h.nome)} (${escapeHtml(h.categoria)})</option>`).join('')
                                    : '<option value="">Todas as habilidades já adicionadas</option>'}
                            </select>
                            <button type="submit" class="btn btn-primary btn-sm" ${availableToOffer.length ? '' : 'disabled'}>Adicionar</button>
                        </form>
                    </div>

                    <div>
                        <label class="form-label" style="display:block;margin-bottom:8px;">Habilidades que desejo aprender</label>
                        <div class="skill-tags" style="margin-bottom:10px;">
                            ${me.habilidadesDesejadas.length
                                ? me.habilidadesDesejadas.map((h) => `
                                    <span class="skill-tag skill-tag-want">
                                        ${escapeHtml(h.nome)}
                                        <button type="button" class="skill-tag-remove remove-skill-btn" data-id="${h.id}" data-tipo="DESEJA_APRENDER" data-nome="${escapeHtml(h.nome)}" title="Remover">×</button>
                                    </span>
                                `).join('')
                                : '<span class="form-hint">Nenhuma habilidade desejada adicionada ainda.</span>'}
                        </div>
                        <form class="add-skill-inline" data-tipo="DESEJA_APRENDER" style="display:flex;gap:8px;">
                            <select class="form-control" name="habilidadeId" ${availableToWant.length ? '' : 'disabled'}>
                                ${availableToWant.length
                                    ? availableToWant.map((h) => `<option value="${h.id}">${escapeHtml(h.nome)} (${escapeHtml(h.categoria)})</option>`).join('')
                                    : '<option value="">Todas as habilidades já adicionadas</option>'}
                            </select>
                            <button type="submit" class="btn btn-secondary btn-sm" ${availableToWant.length ? '' : 'disabled'}>Adicionar</button>
                        </form>
                    </div>
                </div>
            </div>

            <div class="grid-2">
                <div class="card">
                    <div class="card-header">
                        <h3 class="card-title">Histórico de trocas (${trocas.length})</h3>
                        <a href="#/trocas" class="btn btn-soft btn-sm">Gerenciar trocas</a>
                    </div>
                    ${trocas.length ? trocas.slice(0, 6).map((t) => {
                        const parceiro = t.solicitanteId === me.id ? t.destinatarioNome : t.solicitanteNome;
                        return `
                            <div style="padding:12px 0;border-bottom:1px solid var(--border-color);display:flex;justify-content:space-between;align-items:center;gap:10px;">
                                <div>
                                    <strong>${escapeHtml(parceiro)}</strong>
                                    <div class="form-hint">${escapeHtml(t.habilidadeSolicitante.nome)} ↔ ${escapeHtml(t.habilidadeDestinatario.nome)}</div>
                                    <div class="form-hint">Início: ${formatDate(t.dataInicio)}</div>
                                </div>
                                ${statusBadge(t.status)}
                            </div>
                        `;
                    }).join('') : '<p class="form-hint">Você ainda não possui trocas registradas.</p>'}
                </div>

                <div class="card">
                    <div class="card-header">
                        <h3 class="card-title">Minhas avaliações (${avaliacoes.length})</h3>
                    </div>
                    ${avaliacoes.length ? avaliacoes.map((a) => `
                        <div style="padding:12px;border:1px solid var(--border-color);border-radius:12px;margin-bottom:10px;background:var(--bg-page);">
                            <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:4px;">
                                <strong>${escapeHtml(a.avaliadorNome)}</strong>
                                <span class="rating-stars">${icon('star', 14)} ${a.nota.toFixed(1)}</span>
                            </div>
                            <p style="font-size:0.89rem;color:var(--text-secondary);">${escapeHtml(a.comentario || 'Sem comentário.')}</p>
                            <span class="form-hint">${formatDate(a.dataAvaliacao)}</span>
                        </div>
                    `).join('') : '<p class="form-hint">Você ainda não recebeu avaliações.</p>'}
                </div>
            </div>
        `;

        document.getElementById('profile-edit-form')?.addEventListener('submit', async (e) => {
            e.preventDefault();
            const nome = document.getElementById('prof-name').value.trim();
            const descricao = document.getElementById('prof-desc').value.trim();
            const alertBox = document.getElementById('profile-edit-alert');
            const btn = document.getElementById('prof-save-btn');
            alertBox.innerHTML = '';

            if (!nome) {
                alertBox.innerHTML = `<div class="alert alert-error">O nome não pode ficar vazio.</div>`;
                return;
            }

            btn.disabled = true;
            btn.innerHTML = '<span class="spinner spinner-white"></span> Salvando...';
            try {
                const updated = await usuariosApi.atualizarPerfil(nome, descricao);
                updateCurrentUser(updated);
                showToast('Perfil atualizado com sucesso!', 'success');
                renderProfilePage();
            } catch (err) {
                alertBox.innerHTML = `<div class="alert alert-error">${escapeHtml(err.message)}</div>`;
                btn.disabled = false;
                btn.textContent = 'Salvar alterações';
            }
        });

        document.querySelectorAll('.add-skill-inline').forEach((form) => {
            form.addEventListener('submit', async (e) => {
                e.preventDefault();
                const tipo = form.dataset.tipo;
                const select = form.querySelector('select[name="habilidadeId"]');
                const habilidadeId = Number(select?.value);
                if (!habilidadeId) return;
                try {
                    const updated = await usuariosApi.adicionarHabilidade(habilidadeId, tipo);
                    updateCurrentUser(updated);
                    showToast('Habilidade adicionada ao seu perfil!', 'success');
                    renderProfilePage();
                } catch (err) {
                    showToast(err.message, 'error');
                }
            });
        });

        document.querySelectorAll('.remove-skill-btn').forEach((btn) => {
            btn.addEventListener('click', async () => {
                const habilidadeId = Number(btn.dataset.id);
                const tipo = btn.dataset.tipo;
                const nome = btn.dataset.nome;
                const ok = await confirmDialog({
                    title: 'Remover habilidade',
                    message: `Deseja remover "${nome}" da sua lista?`,
                    confirmText: 'Remover',
                    danger: true,
                });
                if (!ok) return;
                try {
                    const updated = await usuariosApi.removerHabilidade(habilidadeId, tipo);
                    updateCurrentUser(updated);
                    showToast('Habilidade removida.', 'info');
                    renderProfilePage();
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

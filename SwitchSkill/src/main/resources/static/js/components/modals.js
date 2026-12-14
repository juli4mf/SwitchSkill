import {
    avaliacoesApi,
    habilidadesApi,
    solicitacoesApi,
    usuariosApi,
} from '../api/apiClient.js';
import { refreshBadges, store } from '../state/store.js';
import {
    closeModal,
    escapeHtml,
    formatDate,
    getInitials,
    icon,
    openModal,
    showToast,
} from '../utils/ui.js';

export async function openProfileModal(userId, { onSwapSuccess = null } = {}) {
    openModal({
        title: 'Perfil do Usuário',
        size: 'lg',
        bodyHtml: `<div style="display:flex;align-items:center;justify-content:center;padding:36px;"><div class="spinner spinner-lg"></div></div>`,
    });

    try {
        const [perfil, avaliacoes] = await Promise.all([
            usuariosApi.buscarPorId(userId),
            avaliacoesApi.porUsuario(userId),
        ]);

        const isMe = store.user && store.user.id === perfil.id;
        const offeredHtml = perfil.habilidadesOferecidas.length
            ? perfil.habilidadesOferecidas.map((h) => `<span class="skill-tag skill-tag-offer">${escapeHtml(h.nome)} · ${escapeHtml(h.nivel)}</span>`).join('')
            : '<span class="form-hint">Nenhuma habilidade oferecida informada.</span>';

        const wantedHtml = perfil.habilidadesDesejadas.length
            ? perfil.habilidadesDesejadas.map((h) => `<span class="skill-tag skill-tag-want">${escapeHtml(h.nome)} · ${escapeHtml(h.nivel)}</span>`).join('')
            : '<span class="form-hint">Nenhuma habilidade desejada informada.</span>';

        const reviewsHtml = avaliacoes.length
            ? avaliacoes.map((a) => `
                <div style="padding:12px;border:1px solid var(--border-color);border-radius:12px;margin-bottom:10px;background:var(--bg-page);">
                    <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:4px;">
                        <strong>${escapeHtml(a.avaliadorNome)}</strong>
                        <span class="rating-stars">${icon('star', 14)} ${a.nota.toFixed(1)}</span>
                    </div>
                    <p style="font-size:0.88rem;color:var(--text-secondary);">${escapeHtml(a.comentario || 'Sem comentário.')}</p>
                    <span class="form-hint">${formatDate(a.dataAvaliacao)}</span>
                </div>
            `).join('')
            : '<p class="form-hint">Este usuário ainda não recebeu avaliações.</p>';

        openModal({
            title: `Perfil de ${perfil.nome}`,
            size: 'lg',
            bodyHtml: `
                <div style="display:flex;gap:18px;align-items:flex-start;flex-wrap:wrap;margin-bottom:20px;">
                    <div class="avatar avatar-lg">${escapeHtml(getInitials(perfil.nome))}</div>
                    <div style="flex:1;min-width:220px;">
                        <div style="display:flex;align-items:center;gap:10px;flex-wrap:wrap;margin-bottom:6px;">
                            <h3 style="font-size:1.3rem;">${escapeHtml(perfil.nome)}</h3>
                            ${perfil.compativel ? `<span class="badge badge-match">${icon('sparkles', 12)} Compatível com você</span>` : ''}
                        </div>
                        <div style="display:flex;gap:16px;flex-wrap:wrap;font-size:0.88rem;color:var(--text-secondary);margin-bottom:10px;">
                            <span class="rating-stars">${icon('star', 15)} ${perfil.reputacaoMedia > 0 ? perfil.reputacaoMedia.toFixed(1) : 'Sem notas'} (${perfil.totalAvaliacoes} avaliações)</span>
                            <span>Membro desde ${formatDate(perfil.dataCadastro)}</span>
                        </div>
                        <p style="color:var(--text-secondary);font-size:0.93rem;">${escapeHtml(perfil.descricao || 'Sem descrição cadastrada.')}</p>
                    </div>
                </div>

                <div class="grid-2" style="margin-bottom:20px;">
                    <div class="card" style="padding:16px;">
                        <h4 style="font-size:0.92rem;margin-bottom:10px;">Ensina / Oferece</h4>
                        <div class="skill-tags">${offeredHtml}</div>
                    </div>
                    <div class="card" style="padding:16px;">
                        <h4 style="font-size:0.92rem;margin-bottom:10px;">Deseja aprender</h4>
                        <div class="skill-tags">${wantedHtml}</div>
                    </div>
                </div>

                <div>
                    <h4 style="font-size:0.96rem;margin-bottom:10px;">Avaliações recebidas (${avaliacoes.length})</h4>
                    ${reviewsHtml}
                </div>
            `,
            footerHtml: isMe ? `
                <button type="button" class="btn btn-secondary" id="profile-modal-close">Fechar</button>
            ` : `
                <button type="button" class="btn btn-secondary" id="profile-modal-close">Fechar</button>
                <button type="button" class="btn btn-primary" id="profile-modal-swap">
                    ${icon('repeat', 16)} Solicitar troca
                </button>
            `,
            onMount: () => {
                document.getElementById('profile-modal-close')?.addEventListener('click', closeModal);
                document.getElementById('profile-modal-swap')?.addEventListener('click', () => {
                    openSwapRequestModal(perfil, { onSuccess: onSwapSuccess });
                });
            },
        });
    } catch (err) {
        openModal({
            title: 'Erro ao carregar perfil',
            bodyHtml: `<div class="alert alert-error">${escapeHtml(err.message)}</div>`,
            footerHtml: `<button type="button" class="btn btn-secondary" onclick="document.getElementById('modal-root').innerHTML=''">Fechar</button>`,
        });
    }
}

export function openSwapRequestModal(partner, { defaultOfferId = null, defaultWantId = null, onSuccess = null } = {}) {
    const me = store.user;
    if (!me) return;

    const myOffers = me.habilidadesOferecidas || [];
    const partnerOffers = partner.habilidadesOferecidas || [];

    if (!myOffers.length) {
        openModal({
            title: 'Cadastre uma habilidade primeiro',
            bodyHtml: `
                <div class="alert alert-info">
                    ${icon('info', 18)}
                    <span>Para solicitar uma troca, você precisa ter pelo menos uma habilidade que sabe ensinar cadastrada no seu perfil.</span>
                </div>
            `,
            footerHtml: `
                <button type="button" class="btn btn-secondary" id="swap-cancel-btn">Fechar</button>
                <button type="button" class="btn btn-primary" id="swap-go-skills">Ir para Habilidades</button>
            `,
            onMount: () => {
                document.getElementById('swap-cancel-btn')?.addEventListener('click', closeModal);
                document.getElementById('swap-go-skills')?.addEventListener('click', () => {
                    closeModal();
                    window.location.hash = '#/habilidades';
                });
            },
        });
        return;
    }

    if (!partnerOffers.length) {
        openModal({
            title: 'Parceiro sem habilidades disponíveis',
            bodyHtml: `
                <div class="alert alert-info">
                    ${icon('info', 18)}
                    <span>${escapeHtml(partner.nome)} ainda não cadastrou habilidades para ensinar no momento.</span>
                </div>
            `,
            footerHtml: `<button type="button" class="btn btn-secondary" id="swap-cancel-btn">Fechar</button>`,
            onMount: () => {
                document.getElementById('swap-cancel-btn')?.addEventListener('click', closeModal);
            },
        });
        return;
    }

    const offerOptions = myOffers.map((h) =>
        `<option value="${h.id}" ${Number(defaultOfferId) === h.id ? 'selected' : ''}>${escapeHtml(h.nome)} (${escapeHtml(h.categoria)})</option>`
    ).join('');

    const wantOptions = partnerOffers.map((h) =>
        `<option value="${h.id}" ${Number(defaultWantId) === h.id ? 'selected' : ''}>${escapeHtml(h.nome)} (${escapeHtml(h.categoria)})</option>`
    ).join('');

    openModal({
        title: `Solicitar troca com ${partner.nome}`,
        bodyHtml: `
            <form id="swap-request-form">
                <div id="swap-modal-error"></div>
                <p style="font-size:0.9rem;color:var(--text-secondary);margin-bottom:16px;">
                    Escolha o conhecimento que você vai ensinar e o que deseja aprender com <strong>${escapeHtml(partner.nome)}</strong>.
                </p>
                <div class="form-group">
                    <label class="form-label" for="swap-offer-select">Habilidade que você ensina</label>
                    <select class="form-control" id="swap-offer-select" required>${offerOptions}</select>
                </div>
                <div class="form-group">
                    <label class="form-label" for="swap-want-select">Habilidade que você deseja aprender com ${escapeHtml(partner.nome)}</label>
                    <select class="form-control" id="swap-want-select" required>${wantOptions}</select>
                </div>
            </form>
        `,
        footerHtml: `
            <button type="button" class="btn btn-secondary" id="swap-cancel-btn">Cancelar</button>
            <button type="submit" form="swap-request-form" class="btn btn-primary" id="swap-submit-btn">
                ${icon('send', 16)} Enviar solicitação
            </button>
        `,
        onMount: () => {
            document.getElementById('swap-cancel-btn')?.addEventListener('click', closeModal);
            document.getElementById('swap-request-form')?.addEventListener('submit', async (e) => {
                e.preventDefault();
                const errBox = document.getElementById('swap-modal-error');
                const submitBtn = document.getElementById('swap-submit-btn');
                const offeredId = Number(document.getElementById('swap-offer-select').value);
                const desiredId = Number(document.getElementById('swap-want-select').value);

                errBox.innerHTML = '';
                submitBtn.disabled = true;
                submitBtn.innerHTML = '<span class="spinner spinner-white"></span> Enviando...';

                try {
                    await solicitacoesApi.criar(partner.id, offeredId, desiredId);
                    await refreshBadges();
                    closeModal();
                    showToast(`Solicitação enviada para ${partner.nome}!`, 'success');
                    if (onSuccess) onSuccess();
                } catch (err) {
                    errBox.innerHTML = `<div class="alert alert-error">${escapeHtml(err.message)}</div>`;
                    submitBtn.disabled = false;
                    submitBtn.innerHTML = `${icon('send', 16)} Enviar solicitação`;
                }
            });
        },
    });
}

export function openRatingModal(troca, { onSuccess = null } = {}) {
    const me = store.user;
    if (!me) return;
    const outroNome = troca.solicitanteId === me.id ? troca.destinatarioNome : troca.solicitanteNome;
    let selectedNota = 5;

    openModal({
        title: `Avaliar troca com ${outroNome}`,
        bodyHtml: `
            <form id="rating-form">
                <div id="rating-modal-error"></div>
                <p style="font-size:0.9rem;color:var(--text-secondary);margin-bottom:14px;">
                    Como foi sua experiência de aprendizagem com <strong>${escapeHtml(outroNome)}</strong>?
                </p>
                <div class="form-group">
                    <label class="form-label">Nota (1 a 5 estrelas)</label>
                    <div class="stars-picker" id="stars-picker">
                        ${[1, 2, 3, 4, 5].map((n) => `<button type="button" class="star-btn filled" data-star="${n}" aria-label="${n} estrelas">★</button>`).join('')}
                    </div>
                    <span class="form-hint" id="rating-label">Nota selecionada: 5.0</span>
                </div>
                <div class="form-group">
                    <label class="form-label" for="rating-comment">Comentário (opcional)</label>
                    <textarea class="form-control" id="rating-comment" placeholder="Conte como foi a mentoria, didática e organização..."></textarea>
                </div>
            </form>
        `,
        footerHtml: `
            <button type="button" class="btn btn-secondary" id="rating-cancel-btn">Cancelar</button>
            <button type="submit" form="rating-form" class="btn btn-primary" id="rating-submit-btn">
                ${icon('star', 16)} Enviar avaliação
            </button>
        `,
        onMount: () => {
            const buttons = Array.from(document.querySelectorAll('#stars-picker .star-btn'));
            const label = document.getElementById('rating-label');

            const paintStars = (val) => {
                buttons.forEach((btn) => {
                    const starVal = Number(btn.dataset.star);
                    btn.classList.toggle('filled', starVal <= val);
                });
                if (label) label.textContent = `Nota selecionada: ${val.toFixed(1)}`;
            };

            buttons.forEach((btn) => {
                btn.addEventListener('click', () => {
                    selectedNota = Number(btn.dataset.star);
                    paintStars(selectedNota);
                });
            });

            document.getElementById('rating-cancel-btn')?.addEventListener('click', closeModal);
            document.getElementById('rating-form')?.addEventListener('submit', async (e) => {
                e.preventDefault();
                const errBox = document.getElementById('rating-modal-error');
                const submitBtn = document.getElementById('rating-submit-btn');
                const comentario = document.getElementById('rating-comment').value.trim();

                errBox.innerHTML = '';
                submitBtn.disabled = true;
                submitBtn.innerHTML = '<span class="spinner spinner-white"></span> Salvando...';

                try {
                    await avaliacoesApi.criar(troca.id, selectedNota, comentario);
                    closeModal();
                    showToast('Avaliação registrada com sucesso!', 'success');
                    if (onSuccess) onSuccess();
                } catch (err) {
                    errBox.innerHTML = `<div class="alert alert-error">${escapeHtml(err.message)}</div>`;
                    submitBtn.disabled = false;
                    submitBtn.innerHTML = `${icon('star', 16)} Enviar avaliação`;
                }
            });
        },
    });
}

export function openCreateSkillModal({ onCreated = null } = {}) {
    const categorias = [
        'Programação', 'Design', 'Idiomas', 'Música', 'Fotografia',
        'Marketing', 'Matemática', 'Tecnologia', 'Artes', 'Negócios', 'Audiovisual',
    ];
    const catOptions = categorias.map((c) => `<option value="${escapeHtml(c)}">${escapeHtml(c)}</option>`).join('');

    openModal({
        title: 'Cadastrar nova habilidade no catálogo',
        bodyHtml: `
            <form id="create-skill-form">
                <div id="create-skill-error"></div>
                <div class="form-group">
                    <label class="form-label" for="skill-name">Nome da habilidade</label>
                    <input type="text" class="form-control" id="skill-name" required placeholder="Ex: React, Violão, Inglês Técnico">
                </div>
                <div class="form-group">
                    <label class="form-label" for="skill-category">Categoria</label>
                    <select class="form-control" id="skill-category" required>${catOptions}</select>
                </div>
                <div class="form-group">
                    <label class="form-label" for="skill-level">Nível</label>
                    <select class="form-control" id="skill-level" required>
                        <option value="Básico">Básico</option>
                        <option value="Intermediário" selected>Intermediário</option>
                        <option value="Avançado">Avançado</option>
                    </select>
                </div>
            </form>
        `,
        footerHtml: `
            <button type="button" class="btn btn-secondary" id="skill-cancel-btn">Cancelar</button>
            <button type="submit" form="create-skill-form" class="btn btn-primary" id="skill-submit-btn">
                ${icon('plus', 16)} Cadastrar habilidade
            </button>
        `,
        onMount: () => {
            document.getElementById('skill-cancel-btn')?.addEventListener('click', closeModal);
            document.getElementById('create-skill-form')?.addEventListener('submit', async (e) => {
                e.preventDefault();
                const errBox = document.getElementById('create-skill-error');
                const submitBtn = document.getElementById('skill-submit-btn');
                const nome = document.getElementById('skill-name').value.trim();
                const categoria = document.getElementById('skill-category').value;
                const nivel = document.getElementById('skill-level').value;

                errBox.innerHTML = '';
                submitBtn.disabled = true;
                submitBtn.innerHTML = '<span class="spinner spinner-white"></span> Cadastrando...';

                try {
                    const criada = await habilidadesApi.criar(nome, categoria, nivel);
                    closeModal();
                    showToast(`Habilidade "${criada.nome}" cadastrada no catálogo!`, 'success');
                    if (onCreated) onCreated(criada);
                } catch (err) {
                    errBox.innerHTML = `<div class="alert alert-error">${escapeHtml(err.message)}</div>`;
                    submitBtn.disabled = false;
                    submitBtn.innerHTML = `${icon('plus', 16)} Cadastrar habilidade`;
                }
            });
        },
    });
}

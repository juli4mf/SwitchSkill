import { mensagensApi } from '../api/apiClient.js';
import { openProfileModal } from '../components/modals.js';
import { loadingStateHtml, renderAppShell } from '../components/shell.js';
import { refreshBadges, store } from '../state/store.js';
import { escapeHtml, formatDateTime, getInitials, icon, showToast } from '../utils/ui.js';

export async function renderMessagesPage({ query = '' } = {}) {
    renderAppShell({
        pageTitle: 'Mensagens',
        activeRoute: '/mensagens',
        contentHtml: loadingStateHtml('Carregando suas conversas...'),
    });

    const params = new URLSearchParams(query);
    let selectedPartnerId = params.get('parceiro') ? Number(params.get('parceiro')) : null;
    let conversas = [];
    let mensagens = [];
    let pollTimer = null;

    const cleanup = () => {
        if (pollTimer) {
            clearInterval(pollTimer);
            pollTimer = null;
        }
    };

    const renderMessagesList = () => {
        const container = document.getElementById('chat-messages-box');
        if (!container) return;
        const me = store.user;

        if (!mensagens.length) {
            container.innerHTML = `
                <div style="margin:auto;text-align:center;color:var(--text-muted);max-width:340px;">
                    <p>Nenhuma mensagem enviada ainda nesta conversa. Diga olá para combinar os detalhes da sua troca!</p>
                </div>
            `;
            return;
        }

        container.innerHTML = mensagens.map((m) => {
            const mine = m.remetenteId === me.id;
            return `
                <div class="msg-row ${mine ? 'mine' : 'theirs'}">
                    <div class="msg-bubble">${escapeHtml(m.conteudo)}</div>
                    <div class="msg-meta">
                        ${escapeHtml(mine ? 'Você' : m.remetenteNome)} · ${formatDateTime(m.dataEnvio)}
                    </div>
                </div>
            `;
        }).join('');
        container.scrollTop = container.scrollHeight;
    };

    const loadConversation = async (partnerId, { silent = false } = {}) => {
        if (!partnerId) return;
        selectedPartnerId = partnerId;
        const headerName = document.getElementById('chat-active-name');
        const headerDesc = document.getElementById('chat-active-desc');
        const partner = conversas.find((c) => c.parceiroId === partnerId);

        if (headerName && partner) headerName.textContent = partner.parceiroNome;
        if (headerDesc && partner) headerDesc.textContent = partner.parceiroDescricao || 'Participante da troca';

        if (!silent) {
            const box = document.getElementById('chat-messages-box');
            if (box) box.innerHTML = '<div style="margin:auto;"><div class="spinner spinner-lg"></div></div>';
        }

        try {
            mensagens = await mensagensApi.abrirConversa(partnerId);
            renderMessagesList();
            await refreshBadges();
        } catch (err) {
            if (!silent) {
                const box = document.getElementById('chat-messages-box');
                if (box) box.innerHTML = `<div class="alert alert-error">${escapeHtml(err.message)}</div>`;
            }
        }
    };

    const drawLayout = () => {
        const content = document.getElementById('page-content');
        if (!conversas.length) {
            content.innerHTML = `
                <div class="empty-state">
                    <div class="empty-state-icon">${icon('message', 26)}</div>
                    <h3>Nenhuma conversa disponível</h3>
                    <p>Você pode conversar com usuários com quem possui uma solicitação ou troca ativa. Encontre um parceiro e envie uma solicitação!</p>
                    <a href="#/parceiros" class="btn btn-primary">Encontrar parceiros</a>
                </div>
            `;
            return;
        }

        if (!selectedPartnerId || !conversas.some((c) => c.parceiroId === selectedPartnerId)) {
            selectedPartnerId = conversas[0].parceiroId;
        }

        const activePartner = conversas.find((c) => c.parceiroId === selectedPartnerId);

        content.innerHTML = `
            <div class="chat-layout">
                <aside class="chat-sidebar">
                    <div class="chat-sidebar-header">
                        <span>Conversas (${conversas.length})</span>
                        <button type="button" class="btn btn-ghost btn-sm" id="chat-refresh-btn" title="Atualizar conversas">Atualizar</button>
                    </div>
                    <div class="chat-list" id="chat-threads-list">
                        ${conversas.map((c) => `
                            <button type="button" class="chat-thread-item ${c.parceiroId === selectedPartnerId ? 'active' : ''}" data-id="${c.parceiroId}">
                                <div class="avatar avatar-sm">${escapeHtml(getInitials(c.parceiroNome))}</div>
                                <div class="chat-thread-meta">
                                    <div style="display:flex;justify-content:space-between;align-items:center;gap:6px;">
                                        <strong style="font-size:0.93rem;">${escapeHtml(c.parceiroNome)}</strong>
                                        ${c.naoLidas > 0 ? `<span class="nav-badge">${c.naoLidas}</span>` : ''}
                                    </div>
                                    <div class="chat-thread-preview">${escapeHtml(c.ultimaMensagem || 'Iniciar conversa...')}</div>
                                </div>
                            </button>
                        `).join('')}
                    </div>
                </aside>

                <section class="chat-main">
                    <div class="chat-header">
                        <div style="display:flex;align-items:center;gap:12px;">
                            <div class="avatar avatar-sm">${escapeHtml(getInitials(activePartner?.parceiroNome))}</div>
                            <div>
                                <strong id="chat-active-name">${escapeHtml(activePartner?.parceiroNome || '')}</strong>
                                <div class="form-hint" id="chat-active-desc">${escapeHtml(activePartner?.parceiroDescricao || 'Participante SwitchSkill')}</div>
                            </div>
                        </div>
                        <button type="button" class="btn btn-secondary btn-sm" id="chat-view-profile">
                            ${icon('user', 14)} Ver perfil
                        </button>
                    </div>

                    <div class="chat-messages" id="chat-messages-box"></div>

                    <form class="chat-compose" id="chat-compose-form">
                        <input type="text" class="form-control" id="chat-input" placeholder="Escreva uma mensagem..." autocomplete="off" required>
                        <button type="submit" class="btn btn-primary" id="chat-send-btn">
                            ${icon('send', 16)} Enviar
                        </button>
                    </form>
                </section>
            </div>
        `;

        document.querySelectorAll('.chat-thread-item').forEach((item) => {
            item.addEventListener('click', async () => {
                const pid = Number(item.dataset.id);
                document.querySelectorAll('.chat-thread-item').forEach((el) => el.classList.remove('active'));
                item.classList.add('active');
                const badge = item.querySelector('.nav-badge');
                if (badge) badge.remove();
                await loadConversation(pid);
            });
        });

        document.getElementById('chat-view-profile')?.addEventListener('click', () => {
            if (selectedPartnerId) openProfileModal(selectedPartnerId);
        });

        document.getElementById('chat-refresh-btn')?.addEventListener('click', async () => {
            conversas = await mensagensApi.conversas();
            drawLayout();
            await loadConversation(selectedPartnerId);
        });

        document.getElementById('chat-compose-form')?.addEventListener('submit', async (e) => {
            e.preventDefault();
            const input = document.getElementById('chat-input');
            const btn = document.getElementById('chat-send-btn');
            const texto = input.value.trim();
            if (!texto || !selectedPartnerId) return;

            btn.disabled = true;
            try {
                const enviada = await mensagensApi.enviar(selectedPartnerId, texto);
                input.value = '';
                mensagens.push(enviada);
                renderMessagesList();
                conversas = await mensagensApi.conversas();
            } catch (err) {
                showToast(err.message, 'error');
            } finally {
                btn.disabled = false;
                input.focus();
            }
        });
    };

    try {
        conversas = await mensagensApi.conversas();
        drawLayout();
        if (selectedPartnerId) {
            await loadConversation(selectedPartnerId);
            pollTimer = setInterval(async () => {
                if (!document.getElementById('chat-messages-box')) {
                    cleanup();
                    return;
                }
                await loadConversation(selectedPartnerId, { silent: true });
            }, 4500);
        }
    } catch (err) {
        document.getElementById('page-content').innerHTML = `
            <div class="alert alert-error">${icon('alert', 18)}<span>${escapeHtml(err.message)}</span></div>
        `;
    }

    return cleanup;
}

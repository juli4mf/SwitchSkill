import { authApi } from '../api/apiClient.js';
import { clearSession, store } from '../state/store.js';
import { confirmDialog, escapeHtml, getInitials, getTheme, icon, showToast, toggleTheme } from '../utils/ui.js';

export function brandLogoHtml() {
    return `
        <a href="#/" class="brand-mark">
            <span class="brand-icon">${icon('swap', 20)}</span>
            <span>Switch<span class="brand-text-accent">Skill</span></span>
        </a>
    `;
}

export function renderPublicShell(contentHtml) {
    const app = document.getElementById('app');
    const isDark = getTheme() === 'dark';
    const loggedIn = Boolean(store.user);

    app.innerHTML = `
        <header class="public-header">
            <div class="container public-nav">
                ${brandLogoHtml()}
                <nav class="public-links" aria-label="Navegação principal">
                    <a href="#/" data-scroll="como-funciona">Como funciona</a>
                    <a href="#/" data-scroll="beneficios">Benefícios</a>
                    <a href="#/" data-scroll="habilidades-populares">Habilidades</a>
                </nav>
                <div class="public-actions">
                    <button type="button" class="icon-btn" id="theme-toggle-btn" title="Alternar tema" aria-label="Alternar tema claro ou escuro">
                        ${icon(isDark ? 'sun' : 'moon', 18)}
                    </button>
                    ${loggedIn ? `
                        <a href="#/dashboard" class="btn btn-primary btn-sm">Ir para meu painel</a>
                    ` : `
                        <a href="#/login" class="btn btn-secondary btn-sm">Entrar</a>
                        <a href="#/register" class="btn btn-primary btn-sm">Cadastrar-se</a>
                    `}
                </div>
            </div>
        </header>
        <main>${contentHtml}</main>
        <footer class="public-footer">
            <div class="container" style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:12px;">
                <div><strong>SwitchSkill</strong> — Aprendizagem colaborativa entre pessoas reais.</div>
                <div>Desenvolvido com Java, Spring Boot & MySQL</div>
            </div>
        </footer>
    `;

    document.getElementById('theme-toggle-btn')?.addEventListener('click', () => {
        const next = toggleTheme();
        const btn = document.getElementById('theme-toggle-btn');
        if (btn) btn.innerHTML = icon(next === 'dark' ? 'sun' : 'moon', 18);
    });

    document.querySelectorAll('[data-scroll]').forEach((link) => {
        link.addEventListener('click', (e) => {
            const targetId = link.getAttribute('data-scroll');
            const targetEl = document.getElementById(targetId);
            if (targetEl) {
                e.preventDefault();
                targetEl.scrollIntoView({ behavior: 'smooth' });
            }
        });
    });
}

const MENU_ITEMS = [
    { route: '/dashboard', label: 'Início', icon: 'home' },
    { route: '/perfil', label: 'Meu perfil', icon: 'user' },
    { route: '/habilidades', label: 'Habilidades', icon: 'book' },
    { route: '/parceiros', label: 'Encontrar parceiros', icon: 'sparkles' },
    { route: '/solicitacoes', label: 'Solicitações', icon: 'inbox', badgeKey: 'solicitacoesPendentes' },
    { route: '/trocas', label: 'Minhas trocas', icon: 'repeat' },
    { route: '/mensagens', label: 'Mensagens', icon: 'message', badgeKey: 'mensagensNaoLidas' },
    { route: '/notificacoes', label: 'Notificações', icon: 'bell', badgeKey: 'notificacoesNaoLidas' },
    { route: '/configuracoes', label: 'Configurações', icon: 'settings' },
];

export function renderAppShell({ pageTitle, activeRoute, contentHtml }) {
    const app = document.getElementById('app');
    const user = store.user;
    const isDark = getTheme() === 'dark';

    const navHtml = MENU_ITEMS.map((item) => {
        const active = activeRoute === item.route ? 'active' : '';
        const count = item.badgeKey ? store.badges[item.badgeKey] || 0 : 0;
        const badgeHtml = count > 0 ? `<span class="nav-badge" data-badge="${item.badgeKey}">${count}</span>` : '';
        return `
            <a href="#${item.route}" class="nav-item ${active}">
                <span class="nav-item-left">${icon(item.icon, 18)}<span>${escapeHtml(item.label)}</span></span>
                ${badgeHtml}
            </a>
        `;
    }).join('');

    app.innerHTML = `
        <div class="app-shell">
            <div class="sidebar-backdrop" id="sidebar-backdrop"></div>
            <aside class="sidebar" id="app-sidebar">
                <div class="sidebar-header">
                    ${brandLogoHtml()}
                    <button type="button" class="icon-btn mobile-menu-btn" id="sidebar-close-btn" aria-label="Fechar menu">
                        ${icon('x', 18)}
                    </button>
                </div>
                <nav class="sidebar-nav" aria-label="Menu do sistema">
                    ${navHtml}
                </nav>
                <div class="sidebar-footer">
                    <button type="button" class="nav-item" id="logout-btn" style="width:100%;color:var(--danger-text);">
                        <span class="nav-item-left">${icon('logout', 18)}<span>Sair da conta</span></span>
                    </button>
                </div>
            </aside>

            <div class="app-main">
                <header class="topbar">
                    <div class="topbar-left">
                        <button type="button" class="icon-btn mobile-menu-btn" id="sidebar-open-btn" aria-label="Abrir menu">
                            ${icon('menu', 18)}
                        </button>
                        <h1 class="topbar-title">${escapeHtml(pageTitle)}</h1>
                    </div>
                    <div class="topbar-right">
                        <button type="button" class="icon-btn" id="theme-toggle-btn" title="Alternar modo claro/escuro" aria-label="Alternar tema">
                            ${icon(isDark ? 'sun' : 'moon', 18)}
                        </button>
                        <a href="#/notificacoes" class="icon-btn" title="Notificações" aria-label="Notificações">
                            ${icon('bell', 18)}
                            ${store.badges.notificacoesNaoLidas > 0 ? `<span class="nav-badge" style="position:absolute;top:-5px;right:-5px;min-width:18px;height:18px;font-size:0.68rem;">${store.badges.notificacoesNaoLidas}</span>` : ''}
                        </a>
                        <a href="#/perfil" style="display:flex;align-items:center;gap:10px;padding:4px 8px;border-radius:12px;">
                            <div class="avatar avatar-sm">${escapeHtml(getInitials(user?.nome))}</div>
                            <span style="font-weight:600;font-size:0.9rem;">${escapeHtml(user?.nome || '')}</span>
                        </a>
                    </div>
                </header>
                <main class="page-content fade-in" id="page-content">${contentHtml}</main>
            </div>
        </div>
    `;

    const sidebar = document.getElementById('app-sidebar');
    const backdrop = document.getElementById('sidebar-backdrop');
    const toggleDrawer = (open) => {
        sidebar?.classList.toggle('open', open);
        backdrop?.classList.toggle('open', open);
    };

    document.getElementById('sidebar-open-btn')?.addEventListener('click', () => toggleDrawer(true));
    document.getElementById('sidebar-close-btn')?.addEventListener('click', () => toggleDrawer(false));
    backdrop?.addEventListener('click', () => toggleDrawer(false));

    document.getElementById('theme-toggle-btn')?.addEventListener('click', () => {
        const next = toggleTheme();
        const btn = document.getElementById('theme-toggle-btn');
        if (btn) btn.innerHTML = icon(next === 'dark' ? 'sun' : 'moon', 18);
    });

    document.getElementById('logout-btn')?.addEventListener('click', async () => {
        const confirmed = await confirmDialog({
            title: 'Encerrar sessão',
            message: 'Deseja realmente sair da sua conta SwitchSkill?',
            confirmText: 'Sair',
            danger: true,
        });
        if (!confirmed) return;
        try {
            await authApi.logout();
        } catch {
            // Ignore logout network error
        }
        clearSession();
        showToast('Sessão encerrada com sucesso.', 'info');
        window.location.hash = '#/login';
    });
}

export function loadingStateHtml(text = 'Carregando dados...') {
    return `
        <div class="card" style="text-align:center;padding:48px 20px;">
            <div class="spinner spinner-lg" style="margin-bottom:14px;"></div>
            <p style="color:var(--text-secondary);">${escapeHtml(text)}</p>
        </div>
    `;
}

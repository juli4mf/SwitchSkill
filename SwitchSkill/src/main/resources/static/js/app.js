import { onUnauthorized } from './api/apiClient.js';
import { renderLoginPage, renderRegisterPage } from './pages/authPages.js';
import { renderDashboardPage } from './pages/dashboardPage.js';
import { renderLandingPage } from './pages/landingPage.js';
import { renderMessagesPage } from './pages/messagesPage.js';
import { renderNotificationsPage } from './pages/notificationsPage.js';
import { renderPartnersPage } from './pages/partnersPage.js';
import { renderProfilePage } from './pages/profilePage.js';
import { renderRequestsPage } from './pages/requestsPage.js';
import { renderSettingsPage } from './pages/settingsPage.js';
import { renderSkillsPage } from './pages/skillsPage.js';
import { renderTradesPage } from './pages/tradesPage.js';
import { clearSession, refreshBadges, restoreSession, store, subscribe } from './state/store.js';
import { showToast } from './utils/ui.js';

let activeCleanup = null;

function parseHash() {
    const raw = window.location.hash || '#/';
    const clean = raw.startsWith('#') ? raw.slice(1) : raw;
    const [pathPart, queryPart = ''] = clean.split('?');
    const path = pathPart || '/';
    return { path, query: queryPart };
}

const PROTECTED_ROUTES = new Set([
    '/dashboard',
    '/perfil',
    '/habilidades',
    '/parceiros',
    '/solicitacoes',
    '/trocas',
    '/mensagens',
    '/notificacoes',
    '/configuracoes',
]);

async function navigate() {
    if (typeof activeCleanup === 'function') {
        activeCleanup();
        activeCleanup = null;
    }

    const { path, query } = parseHash();
    const isAuth = Boolean(store.user);

    if (PROTECTED_ROUTES.has(path) && !isAuth) {
        window.location.hash = '#/login';
        return;
    }

    if ((path === '/login' || path === '/register') && isAuth) {
        window.location.hash = '#/dashboard';
        return;
    }

    window.scrollTo({ top: 0, behavior: 'auto' });

    switch (path) {
        case '/':
            await renderLandingPage();
            break;
        case '/login':
            renderLoginPage();
            break;
        case '/register':
            renderRegisterPage();
            break;
        case '/dashboard':
            await renderDashboardPage();
            break;
        case '/perfil':
            await renderProfilePage();
            break;
        case '/habilidades':
            await renderSkillsPage();
            break;
        case '/parceiros':
            await renderPartnersPage();
            break;
        case '/solicitacoes':
            await renderRequestsPage();
            break;
        case '/trocas':
            await renderTradesPage();
            break;
        case '/mensagens':
            activeCleanup = await renderMessagesPage({ query });
            break;
        case '/notificacoes':
            await renderNotificationsPage();
            break;
        case '/configuracoes':
            renderSettingsPage();
            break;
        default:
            window.location.hash = isAuth ? '#/dashboard' : '#/';
    }
}

function updateSidebarBadges() {
    document.querySelectorAll('[data-badge]').forEach((el) => {
        const key = el.dataset.badge;
        const count = store.badges[key] || 0;
        el.textContent = String(count);
        el.style.display = count > 0 ? 'inline-flex' : 'none';
    });
}

async function bootstrap() {
    onUnauthorized(() => {
        clearSession();
        showToast('Sua sessão expirou. Faça login novamente.', 'info');
        window.location.hash = '#/login';
    });

    subscribe(() => {
        updateSidebarBadges();
    });

    await restoreSession();
    window.addEventListener('hashchange', navigate);
    await navigate();

    setInterval(() => {
        if (store.user) {
            refreshBadges();
        }
    }, 15000);
}

bootstrap();

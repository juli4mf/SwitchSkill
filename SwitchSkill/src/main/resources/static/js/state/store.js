import { authApi, getToken, mensagensApi, notificacoesApi, setToken, solicitacoesApi } from '../api/apiClient.js';

export const store = {
    user: null,
    badges: {
        solicitacoesPendentes: 0,
        mensagensNaoLidas: 0,
        notificacoesNaoLidas: 0,
    },
};

const listeners = new Set();

export function subscribe(fn) {
    listeners.add(fn);
    return () => listeners.delete(fn);
}

function notify() {
    listeners.forEach((fn) => fn(store));
}

export function setAuthSession(token, user) {
    setToken(token);
    store.user = user;
    notify();
}

export function updateCurrentUser(user) {
    store.user = user;
    notify();
}

export function clearSession() {
    setToken(null);
    store.user = null;
    store.badges = {
        solicitacoesPendentes: 0,
        mensagensNaoLidas: 0,
        notificacoesNaoLidas: 0,
    };
    notify();
}

export async function restoreSession() {
    const token = getToken();
    if (!token) {
        store.user = null;
        return null;
    }
    try {
        const user = await authApi.me();
        store.user = user;
        await refreshBadges();
        return user;
    } catch {
        clearSession();
        return null;
    }
}

export async function refreshBadges() {
    if (!store.user) return;
    try {
        const [solicitacoes, msgs, notifs] = await Promise.all([
            solicitacoesApi.listar('recebidas').catch(() => []),
            mensagensApi.naoLidas().catch(() => []),
            notificacoesApi.listar().catch(() => []),
        ]);
        store.badges = {
            solicitacoesPendentes: solicitacoes.filter((s) => s.status === 'PENDENTE').length,
            mensagensNaoLidas: msgs.length,
            notificacoesNaoLidas: notifs.filter((n) => !n.lida).length,
        };
        notify();
    } catch {
        // Ignore silent badge refresh errors
    }
}

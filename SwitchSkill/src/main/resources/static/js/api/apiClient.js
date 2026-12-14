const TOKEN_KEY = 'switchskill_token';

export function getToken() {
    try {
        return localStorage.getItem(TOKEN_KEY);
    } catch {
        return null;
    }
}

export function setToken(token) {
    try {
        if (token) {
            localStorage.setItem(TOKEN_KEY, token);
        } else {
            localStorage.removeItem(TOKEN_KEY);
        }
    } catch {
        // Ignore storage errors
    }
}

let unauthorizedHandler = null;
export function onUnauthorized(handler) {
    unauthorizedHandler = handler;
}

async function request(path, { method = 'GET', body = null, auth = true } = {}) {
    const headers = { Accept: 'application/json' };
    const token = getToken();

    if (auth && token) {
        headers.Authorization = `Bearer ${token}`;
    }
    if (body !== null) {
        headers['Content-Type'] = 'application/json';
    }

    const response = await fetch(path, {
        method,
        headers,
        body: body !== null ? JSON.stringify(body) : undefined,
    });

    const contentType = response.headers.get('content-type') || '';
    const data = contentType.includes('application/json')
        ? await response.json().catch(() => null)
        : null;

    if (!response.ok) {
        if (response.status === 401 && auth && unauthorizedHandler) {
            unauthorizedHandler();
        }
        const message = (data && (data.erro || data.message))
            || `Erro na requisição (${response.status}).`;
        const error = new Error(message);
        error.status = response.status;
        throw error;
    }

    return data;
}

export const publicApi = {
    resumo: () => request('/api/public/resumo', { auth: false }),
};

export const authApi = {
    login: (email, senha) => request('/api/auth/login', { method: 'POST', body: { email, senha }, auth: false }),
    register: (nome, email, senha, descricao) =>
        request('/api/auth/register', { method: 'POST', body: { nome, email, senha, descricao }, auth: false }),
    me: () => request('/api/auth/me'),
    logout: () => request('/api/auth/logout', { method: 'POST' }),
};

export const usuariosApi = {
    pesquisar: ({ termo = '', habilidadeId = '', categoria = '', apenasCompativeis = false } = {}) => {
        const params = new URLSearchParams();
        if (termo) params.set('termo', termo);
        if (habilidadeId) params.set('habilidadeId', habilidadeId);
        if (categoria) params.set('categoria', categoria);
        if (apenasCompativeis) params.set('apenasCompativeis', 'true');
        const qs = params.toString();
        return request(`/api/usuarios${qs ? `?${qs}` : ''}`);
    },
    buscarPorId: (id) => request(`/api/usuarios/${id}`),
    atualizarPerfil: (nome, descricao) => request('/api/usuarios/me', { method: 'PUT', body: { nome, descricao } }),
    alterarSenha: (senhaAtual, novaSenha) =>
        request('/api/usuarios/me/senha', { method: 'PUT', body: { senhaAtual, novaSenha } }),
    adicionarHabilidade: (habilidadeId, tipo) =>
        request('/api/usuarios/me/habilidades', { method: 'POST', body: { habilidadeId, tipo } }),
    removerHabilidade: (habilidadeId, tipo) =>
        request(`/api/usuarios/me/habilidades/${habilidadeId}?tipo=${encodeURIComponent(tipo)}`, { method: 'DELETE' }),
    dashboard: () => request('/api/usuarios/me/dashboard'),
};

export const habilidadesApi = {
    listar: ({ termo = '', categoria = '' } = {}) => {
        const params = new URLSearchParams();
        if (termo) params.set('termo', termo);
        if (categoria) params.set('categoria', categoria);
        const qs = params.toString();
        return request(`/api/habilidades${qs ? `?${qs}` : ''}`);
    },
    categorias: () => request('/api/habilidades/categorias'),
    criar: (nome, categoria, nivel) =>
        request('/api/habilidades', { method: 'POST', body: { nome, categoria, nivel } }),
};

export const recomendacoesApi = {
    listar: () => request('/api/recomendacoes'),
};

export const solicitacoesApi = {
    listar: (tipo = 'todas') => request(`/api/solicitacoes?tipo=${encodeURIComponent(tipo)}`),
    criar: (destinatarioId, habilidadeOferecidaId, habilidadeDesejadaId) =>
        request('/api/solicitacoes', {
            method: 'POST',
            body: { destinatarioId, habilidadeOferecidaId, habilidadeDesejadaId },
        }),
    responder: (id, resposta) =>
        request(`/api/solicitacoes/${id}/responder`, { method: 'PATCH', body: { resposta } }),
};

export const trocasApi = {
    listar: (status = '') => request(`/api/trocas${status ? `?status=${encodeURIComponent(status)}` : ''}`),
    atualizarStatus: (id, status) =>
        request(`/api/trocas/${id}/status`, { method: 'PATCH', body: { status } }),
};

export const mensagensApi = {
    conversas: () => request('/api/mensagens/conversas'),
    abrirConversa: (parceiroId) => request(`/api/mensagens/conversas/${parceiroId}`),
    enviar: (destinatarioId, conteudo) =>
        request('/api/mensagens', { method: 'POST', body: { destinatarioId, conteudo } }),
    naoLidas: () => request('/api/mensagens/nao-lidas'),
};

export const notificacoesApi = {
    listar: () => request('/api/notificacoes'),
    marcarLida: (id) => request(`/api/notificacoes/${id}/lida`, { method: 'PATCH' }),
    marcarTodasLidas: () => request('/api/notificacoes/todas-lidas', { method: 'PATCH' }),
};

export const avaliacoesApi = {
    porUsuario: (usuarioId) => request(`/api/avaliacoes/usuario/${usuarioId}`),
    criar: (trocaId, nota, comentario) =>
        request('/api/avaliacoes', { method: 'POST', body: { trocaId, nota, comentario } }),
};

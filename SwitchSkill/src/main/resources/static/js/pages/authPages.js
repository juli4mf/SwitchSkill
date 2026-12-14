import { authApi } from '../api/apiClient.js';
import { renderPublicShell } from '../components/shell.js';
import { refreshBadges, setAuthSession } from '../state/store.js';
import { escapeHtml, icon, showToast } from '../utils/ui.js';

export function renderLoginPage() {
    renderPublicShell(`
        <div class="auth-wrapper fade-in">
            <div class="auth-card">
                <h1 class="auth-title">Entrar no SwitchSkill</h1>
                <p class="auth-subtitle">Acesse sua conta para gerenciar suas habilidades, matches e trocas.</p>

                <div id="login-alert"></div>

                <form id="login-form">
                    <div class="form-group">
                        <label class="form-label" for="login-email">E-mail</label>
                        <input type="email" class="form-control" id="login-email" required placeholder="seu@email.com" autocomplete="email">
                    </div>
                    <div class="form-group">
                        <label class="form-label" for="login-password">Senha</label>
                        <input type="password" class="form-control" id="login-password" required placeholder="Sua senha" autocomplete="current-password">
                    </div>
                    <button type="submit" class="btn btn-primary" style="width:100%;margin-top:6px;" id="login-submit">
                        Entrar na plataforma
                    </button>
                </form>

                <p style="text-align:center;margin-top:20px;font-size:0.9rem;color:var(--text-secondary);">
                    Ainda não tem conta?
                    <a href="#/register" style="color:var(--brand-purple);font-weight:600;">Criar conta agora</a>
                </p>
            </div>
        </div>
    `);

    document.getElementById('login-form')?.addEventListener('submit', async (e) => {
        e.preventDefault();
        const alertBox = document.getElementById('login-alert');
        const submitBtn = document.getElementById('login-submit');
        const email = document.getElementById('login-email').value.trim();
        const senha = document.getElementById('login-password').value;

        alertBox.innerHTML = '';
        if (!email || !senha) {
            alertBox.innerHTML = `<div class="alert alert-error">${icon('alert', 18)}<span>Preencha e-mail e senha.</span></div>`;
            return;
        }

        submitBtn.disabled = true;
        submitBtn.innerHTML = '<span class="spinner spinner-white"></span> Entrando...';

        try {
            const resp = await authApi.login(email, senha);
            setAuthSession(resp.token, resp.usuario);
            await refreshBadges();
            showToast(`Bem-vindo(a) de volta, ${resp.usuario.nome}!`, 'success');
            window.location.hash = '#/dashboard';
        } catch (err) {
            alertBox.innerHTML = `<div class="alert alert-error">${icon('alert', 18)}<span>${escapeHtml(err.message)}</span></div>`;
            submitBtn.disabled = false;
            submitBtn.textContent = 'Entrar na plataforma';
        }
    });
}

export function renderRegisterPage() {
    renderPublicShell(`
        <div class="auth-wrapper fade-in">
            <div class="auth-card">
                <h1 class="auth-title">Criar conta gratuita</h1>
                <p class="auth-subtitle">Comece a ensinar o que você domina e aprender novas habilidades.</p>

                <div id="register-alert"></div>

                <form id="register-form">
                    <div class="form-group">
                        <label class="form-label" for="reg-name">Nome completo</label>
                        <input type="text" class="form-control" id="reg-name" required placeholder="Como você gostaria de ser chamado">
                    </div>
                    <div class="form-group">
                        <label class="form-label" for="reg-email">E-mail</label>
                        <input type="email" class="form-control" id="reg-email" required placeholder="nome@dominio.com" autocomplete="email">
                    </div>
                    <div class="form-group">
                        <label class="form-label" for="reg-password">Senha</label>
                        <input type="password" class="form-control" id="reg-password" required minlength="6" placeholder="Mínimo de 6 caracteres" autocomplete="new-password">
                    </div>
                    <div class="form-group">
                        <label class="form-label" for="reg-desc">Descrição pessoal</label>
                        <textarea class="form-control" id="reg-desc" placeholder="Conte um pouco sobre você, suas áreas de interesse e disponibilidade..."></textarea>
                    </div>
                    <button type="submit" class="btn btn-primary" style="width:100%;margin-top:6px;" id="reg-submit">
                        Cadastrar e começar
                    </button>
                </form>

                <p style="text-align:center;margin-top:20px;font-size:0.9rem;color:var(--text-secondary);">
                    Já possui uma conta?
                    <a href="#/login" style="color:var(--brand-purple);font-weight:600;">Fazer login</a>
                </p>
            </div>
        </div>
    `);

    document.getElementById('register-form')?.addEventListener('submit', async (e) => {
        e.preventDefault();
        const alertBox = document.getElementById('register-alert');
        const submitBtn = document.getElementById('reg-submit');

        const nome = document.getElementById('reg-name').value.trim();
        const email = document.getElementById('reg-email').value.trim();
        const senha = document.getElementById('reg-password').value;
        const descricao = document.getElementById('reg-desc').value.trim();

        alertBox.innerHTML = '';
        if (!nome) {
            alertBox.innerHTML = `<div class="alert alert-error">${icon('alert', 18)}<span>Informe seu nome.</span></div>`;
            return;
        }
        if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
            alertBox.innerHTML = `<div class="alert alert-error">${icon('alert', 18)}<span>Informe um e-mail válido.</span></div>`;
            return;
        }
        if (senha.length < 6) {
            alertBox.innerHTML = `<div class="alert alert-error">${icon('alert', 18)}<span>A senha deve ter pelo menos 6 caracteres.</span></div>`;
            return;
        }

        submitBtn.disabled = true;
        submitBtn.innerHTML = '<span class="spinner spinner-white"></span> Criando conta...';

        try {
            const resp = await authApi.register(nome, email, senha, descricao);
            setAuthSession(resp.token, resp.usuario);
            await refreshBadges();
            showToast('Cadastro realizado com sucesso! Bem-vindo(a) ao SwitchSkill.', 'success');
            window.location.hash = '#/dashboard';
        } catch (err) {
            alertBox.innerHTML = `<div class="alert alert-error">${icon('alert', 18)}<span>${escapeHtml(err.message)}</span></div>`;
            submitBtn.disabled = false;
            submitBtn.textContent = 'Cadastrar e começar';
        }
    });
}

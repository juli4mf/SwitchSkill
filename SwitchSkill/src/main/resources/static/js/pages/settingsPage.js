import { usuariosApi } from '../api/apiClient.js';
import { renderAppShell } from '../components/shell.js';
import { store } from '../state/store.js';
import { escapeHtml, getTheme, icon, setTheme, showToast } from '../utils/ui.js';

export function renderSettingsPage() {
    const user = store.user;
    const currentTheme = getTheme();

    renderAppShell({
        pageTitle: 'Configurações',
        activeRoute: '/configuracoes',
        contentHtml: `
            <div class="grid-2">
                <div class="card">
                    <div class="card-header">
                        <h3 class="card-title">Aparência da plataforma</h3>
                    </div>
                    <p style="color:var(--text-secondary);font-size:0.92rem;margin-bottom:18px;">
                        Escolha entre o modo claro e o modo escuro. Sua preferência é salva automaticamente neste navegador.
                    </p>
                    <div style="display:flex;gap:12px;flex-wrap:wrap;">
                        <button type="button" class="btn ${currentTheme === 'light' ? 'btn-primary' : 'btn-secondary'}" id="theme-light-btn">
                            ${icon('sun', 17)} Modo claro
                        </button>
                        <button type="button" class="btn ${currentTheme === 'dark' ? 'btn-primary' : 'btn-secondary'}" id="theme-dark-btn">
                            ${icon('moon', 17)} Modo escuro
                        </button>
                    </div>
                </div>

                <div class="card">
                    <div class="card-header">
                        <h3 class="card-title">Alterar senha</h3>
                    </div>
                    <form id="change-password-form">
                        <div id="pw-alert"></div>
                        <div class="form-group">
                            <label class="form-label" for="pw-current">Senha atual</label>
                            <input type="password" class="form-control" id="pw-current" required autocomplete="current-password">
                        </div>
                        <div class="form-group">
                            <label class="form-label" for="pw-new">Nova senha</label>
                            <input type="password" class="form-control" id="pw-new" required minlength="6" placeholder="Mínimo 6 caracteres" autocomplete="new-password">
                        </div>
                        <div class="form-group">
                            <label class="form-label" for="pw-confirm">Confirmar nova senha</label>
                            <input type="password" class="form-control" id="pw-confirm" required minlength="6" autocomplete="new-password">
                        </div>
                        <button type="submit" class="btn btn-primary" id="pw-submit-btn">Atualizar senha</button>
                    </form>
                </div>
            </div>

            <div class="card" style="margin-top:22px;">
                <div class="card-header">
                    <h3 class="card-title">Informações da conta</h3>
                </div>
                <p style="color:var(--text-secondary);font-size:0.92rem;">
                    Conectado como <strong>${escapeHtml(user?.nome || '')}</strong> (${escapeHtml(user?.email || '')}).
                    Para editar nome, biografia ou habilidades, acesse <a href="#/perfil" style="color:var(--brand-purple);font-weight:600;">Meu perfil</a>.
                </p>
            </div>
        `,
    });

    document.getElementById('theme-light-btn')?.addEventListener('click', () => {
        setTheme('light');
        showToast('Modo claro ativado.', 'info');
        renderSettingsPage();
    });

    document.getElementById('theme-dark-btn')?.addEventListener('click', () => {
        setTheme('dark');
        showToast('Modo escuro ativado.', 'info');
        renderSettingsPage();
    });

    document.getElementById('change-password-form')?.addEventListener('submit', async (e) => {
        e.preventDefault();
        const alertBox = document.getElementById('pw-alert');
        const btn = document.getElementById('pw-submit-btn');
        const atual = document.getElementById('pw-current').value;
        const nova = document.getElementById('pw-new').value;
        const confirma = document.getElementById('pw-confirm').value;

        alertBox.innerHTML = '';
        if (nova.length < 6) {
            alertBox.innerHTML = `<div class="alert alert-error">A nova senha deve ter pelo menos 6 caracteres.</div>`;
            return;
        }
        if (nova !== confirma) {
            alertBox.innerHTML = `<div class="alert alert-error">A confirmação não confere com a nova senha.</div>`;
            return;
        }

        btn.disabled = true;
        btn.innerHTML = '<span class="spinner spinner-white"></span> Atualizando...';

        try {
            await usuariosApi.alterarSenha(atual, nova);
            e.target.reset();
            alertBox.innerHTML = `<div class="alert alert-success">Senha alterada com sucesso!</div>`;
            showToast('Senha atualizada com sucesso!', 'success');
        } catch (err) {
            alertBox.innerHTML = `<div class="alert alert-error">${escapeHtml(err.message)}</div>`;
        } finally {
            btn.disabled = false;
            btn.textContent = 'Atualizar senha';
        }
    });
}

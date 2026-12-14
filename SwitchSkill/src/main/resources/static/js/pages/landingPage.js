import { publicApi } from '../api/apiClient.js';
import { renderPublicShell } from '../components/shell.js';
import { store } from '../state/store.js';
import { escapeHtml, icon } from '../utils/ui.js';

export async function renderLandingPage() {
    const loggedIn = Boolean(store.user);

    renderPublicShell(`
        <section class="hero-section">
            <div class="container hero-grid">
                <div>
                    <div class="hero-eyebrow">${icon('sparkles', 15)} Plataforma colaborativa de aprendizagem</div>
                    <h1 class="hero-title">Compartilhe o que você sabe. <span class="brand-text-accent">Descubra o que pode aprender.</span></h1>
                    <p class="hero-subtitle">
                        No SwitchSkill, você ensina habilidades que domina e aprende novos conhecimentos com pessoas reais — sem mensalidades, com foco em colaboração mútua.
                    </p>
                    <div class="hero-cta">
                        <a href="#/${loggedIn ? 'dashboard' : 'register'}" class="btn btn-primary btn-lg">
                            ${loggedIn ? 'Acessar meu painel' : 'Começar gratuitamente'} ${icon('arrowRight', 18)}
                        </a>
                        ${loggedIn ? '' : '<a href="#/login" class="btn btn-secondary btn-lg">Já tenho conta</a>'}
                    </div>
                    <div class="hero-stats" id="landing-stats">
                        <div class="hero-stat-box">
                            <div class="hero-stat-value">—</div>
                            <div class="hero-stat-label">Pessoas conectadas</div>
                        </div>
                        <div class="hero-stat-box">
                            <div class="hero-stat-value">—</div>
                            <div class="hero-stat-label">Habilidades ativas</div>
                        </div>
                        <div class="hero-stat-box">
                            <div class="hero-stat-value">—</div>
                            <div class="hero-stat-label">Trocas concluídas</div>
                        </div>
                    </div>
                </div>

                <div class="hero-showcase">
                    <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:16px;">
                        <span class="badge badge-match">${icon('sparkles', 13)} Exemplo real de match</span>
                        <span class="form-hint">Compatibilidade 100%</span>
                    </div>

                    <div class="match-demo-card">
                        <div style="display:flex;align-items:center;gap:10px;margin-bottom:10px;">
                            <div class="avatar avatar-sm">AN</div>
                            <div>
                                <strong>Ana</strong>
                                <div class="form-hint">Desenvolvedora Backend</div>
                            </div>
                        </div>
                        <div class="skill-tags">
                            <span class="skill-tag skill-tag-offer">Ensina: Java</span>
                            <span class="skill-tag skill-tag-want">Quer aprender: Design</span>
                        </div>
                    </div>

                    <div class="match-connector">
                        ${icon('repeat', 18)}
                        <span>Troca mútua recomendada</span>
                    </div>

                    <div class="match-demo-card">
                        <div style="display:flex;align-items:center;gap:10px;margin-bottom:10px;">
                            <div class="avatar avatar-sm">CA</div>
                            <div>
                                <strong>Carlos</strong>
                                <div class="form-hint">Designer & Ilustrador</div>
                            </div>
                        </div>
                        <div class="skill-tags">
                            <span class="skill-tag skill-tag-offer">Ensina: Design</span>
                            <span class="skill-tag skill-tag-want">Quer aprender: Java</span>
                        </div>
                    </div>
                </div>
            </div>
        </section>

        <section class="section" id="como-funciona">
            <div class="container">
                <div class="section-header">
                    <h2>Como o SwitchSkill funciona</h2>
                    <p>Em poucos minutos você configura seu perfil e encontra parceiros com interesses complementares aos seus.</p>
                </div>
                <div class="grid-3">
                    <div class="card card-hover">
                        <div class="step-number">1</div>
                        <h3 style="margin-bottom:8px;">Cadastre suas habilidades</h3>
                        <p style="color:var(--text-secondary);font-size:0.93rem;">
                            Informe o que você domina para ensinar e o que gostaria de aprender em categorias como Programação, Design, Idiomas e muito mais.
                        </p>
                    </div>
                    <div class="card card-hover">
                        <div class="step-number">2</div>
                        <h3 style="margin-bottom:8px;">Receba matches inteligentes</h3>
                        <p style="color:var(--text-secondary);font-size:0.93rem;">
                            Nosso sistema identifica automaticamente pessoas que oferecem o que você procura e querem aprender o que você ensina.
                        </p>
                    </div>
                    <div class="card card-hover">
                        <div class="step-number">3</div>
                        <h3 style="margin-bottom:8px;">Converse, troque e avalie</h3>
                        <p style="color:var(--text-secondary);font-size:0.93rem;">
                            Envie uma solicitação, combine os encontros pelo chat integrado, conclua a troca e deixe uma avaliação para fortalecer a comunidade.
                        </p>
                    </div>
                </div>
            </div>
        </section>

        <section class="section" id="beneficios" style="padding-top:20px;">
            <div class="container">
                <div class="section-header">
                    <h2>Por que aprender em comunidade?</h2>
                    <p>Uma jornada prática, humana e acessível para evoluir continuamente.</p>
                </div>
                <div class="grid-3">
                    <div class="card">
                        <div class="kpi-icon" style="margin-bottom:14px;">${icon('users', 22)}</div>
                        <h3 style="margin-bottom:8px;">Aprendizagem personalizada</h3>
                        <p style="color:var(--text-secondary);font-size:0.92rem;">Tire dúvidas em tempo real com quem pratica aquela habilidade no dia a dia.</p>
                    </div>
                    <div class="card">
                        <div class="kpi-icon" style="margin-bottom:14px;">${icon('shield', 22)}</div>
                        <h3 style="margin-bottom:8px;">Confiança e reputação</h3>
                        <p style="color:var(--text-secondary);font-size:0.92rem;">Avaliações verificadas após trocas concluídas ajudam você a escolher os melhores parceiros.</p>
                    </div>
                    <div class="card">
                        <div class="kpi-icon" style="margin-bottom:14px;">${icon('message', 22)}</div>
                        <h3 style="margin-bottom:8px;">Tudo em um só lugar</h3>
                        <p style="color:var(--text-secondary);font-size:0.92rem;">Solicitações, acompanhamento de trocas, mensagens e notificações integrados em tempo real.</p>
                    </div>
                </div>
            </div>
        </section>

        <section class="section" id="habilidades-populares" style="padding-top:20px;">
            <div class="container">
                <div class="section-header">
                    <h2>Habilidades populares na plataforma</h2>
                    <p>Confira algumas das áreas mais procuradas e compartilhadas pelos participantes.</p>
                </div>
                <div class="grid-4" id="popular-skills-grid">
                    <div class="card"><div class="spinner"></div></div>
                </div>
            </div>
        </section>

        <section class="section" style="padding-top:16px;">
            <div class="container">
                <div class="cta-banner">
                    <h2>Pronto para começar sua próxima troca?</h2>
                    <p>Crie sua conta em segundos e encontre alguém disposto a ensinar exatamente o que você quer aprender.</p>
                    <a href="#/${loggedIn ? 'parceiros' : 'register'}" class="btn btn-white btn-lg">
                        ${loggedIn ? 'Encontrar parceiros agora' : 'Criar conta gratuita'}
                    </a>
                </div>
            </div>
        </section>
    `);

    try {
        const resumo = await publicApi.resumo();
        const statsEl = document.getElementById('landing-stats');
        if (statsEl) {
            statsEl.innerHTML = `
                <div class="hero-stat-box">
                    <div class="hero-stat-value">${resumo.totalUsuarios ?? 0}</div>
                    <div class="hero-stat-label">Pessoas conectadas</div>
                </div>
                <div class="hero-stat-box">
                    <div class="hero-stat-value">${resumo.totalHabilidades ?? 0}</div>
                    <div class="hero-stat-label">Habilidades no catálogo</div>
                </div>
                <div class="hero-stat-box">
                    <div class="hero-stat-value">${resumo.trocasConcluidas ?? 0}</div>
                    <div class="hero-stat-label">Trocas concluídas</div>
                </div>
            `;
        }

        const skillsGrid = document.getElementById('popular-skills-grid');
        const populares = resumo.habilidadesPopulares || [];
        if (skillsGrid) {
            skillsGrid.innerHTML = populares.length
                ? populares.map((h) => `
                    <div class="card card-hover">
                        <span class="badge badge-purple" style="margin-bottom:10px;">${escapeHtml(h.categoria)}</span>
                        <h3 style="font-size:1.05rem;margin-bottom:4px;">${escapeHtml(h.nome)}</h3>
                        <p class="form-hint" style="margin-bottom:12px;">Nível: ${escapeHtml(h.nivel)}</p>
                        <div style="display:flex;justify-content:space-between;font-size:0.82rem;color:var(--text-secondary);">
                            <span>${h.totalOferecem ?? 0} ensinam</span>
                            <span>${h.totalDesejam ?? 0} buscam</span>
                        </div>
                    </div>
                `).join('')
                : '<p class="form-hint">Nenhuma habilidade cadastrada ainda.</p>';
        }
    } catch {
        const skillsGrid = document.getElementById('popular-skills-grid');
        if (skillsGrid) {
            skillsGrid.innerHTML = '<div class="card" style="grid-column:1/-1;text-align:center;"><p class="form-hint">Não foi possível carregar as habilidades populares no momento.</p></div>';
        }
    }
}

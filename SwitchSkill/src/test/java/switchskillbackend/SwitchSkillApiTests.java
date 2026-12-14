package switchskillbackend;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;
import switchskillbackend.config.PasswordUtil;
import switchskillbackend.config.TokenService;
import switchskillbackend.model.Avaliacao;
import switchskillbackend.model.Habilidade;
import switchskillbackend.model.Mensagem;
import switchskillbackend.model.NotificacaoTroca;
import switchskillbackend.model.SolicitacaoTroca;
import switchskillbackend.model.Troca;
import switchskillbackend.model.Usuario;
import switchskillbackend.repository.AvaliacaoRepository;
import switchskillbackend.repository.HabilidadeRepository;
import switchskillbackend.repository.MensagemRepository;
import switchskillbackend.repository.NotificacaoRepository;
import switchskillbackend.repository.TrocaRepository;
import switchskillbackend.repository.UsuarioRepository;
import switchskillbackend.service.RecomendacaoService;

@SpringBootTest(properties = {
        "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration,org.springframework.boot.autoconfigure.jdbc.DataSourceTransactionManagerAutoConfiguration",
        "switchskill.auth.secret=test-secret-key-with-at-least-32-chars"
})
@AutoConfigureMockMvc
class SwitchSkillApiTests {

    @TestConfiguration
    static class NoOpTxConfig {
        @Bean
        @Primary
        PlatformTransactionManager transactionManager() {
            return new PlatformTransactionManager() {
                @Override
                public TransactionStatus getTransaction(TransactionDefinition definition) {
                    return new SimpleTransactionStatus();
                }

                @Override
                public void commit(TransactionStatus status) {
                }

                @Override
                public void rollback(TransactionStatus status) {
                }
            };
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private PasswordUtil passwordUtil;

    @MockitoBean
    private UsuarioRepository usuarioRepository;

    @MockitoBean
    private HabilidadeRepository habilidadeRepository;

    @MockitoBean
    private TrocaRepository trocaRepository;

    @MockitoBean
    private AvaliacaoRepository avaliacaoRepository;

    @MockitoBean
    private MensagemRepository mensagemRepository;

    @MockitoBean
    private NotificacaoRepository notificacaoRepository;

    private Usuario ana;
    private Usuario carlos;
    private Habilidade javaSkill;
    private Habilidade designSkill;
    private String anaToken;

    @BeforeEach
    void setup() throws Exception {
        javaSkill = new Habilidade(1, "Java", "Programação", "Intermediário");
        designSkill = new Habilidade(2, "Design", "Arte", "Básico");

        String anaHash = passwordUtil.hash("123456");
        ana = new Usuario(1001, "Ana", "ana@email.com", anaHash, "Dev Java", LocalDateTime.now());
        ana.adicionarHabilidadeOferecida(javaSkill);
        ana.adicionarHabilidadeDesejada(designSkill);

        String carlosHash = passwordUtil.hash("654321");
        carlos = new Usuario(1002, "Carlos", "carlos@email.com", carlosHash, "Designer", LocalDateTime.now());
        carlos.adicionarHabilidadeOferecida(designSkill);
        carlos.adicionarHabilidadeDesejada(javaSkill);

        anaToken = tokenService.gerarToken(ana.getId(), ana.getEmail());

        when(usuarioRepository.buscarPorId(1001)).thenReturn(ana);
        when(usuarioRepository.buscarPorId(1002)).thenReturn(carlos);
        when(usuarioRepository.buscarPorEmail("ana@email.com")).thenReturn(ana);
        when(usuarioRepository.listarTodos()).thenReturn(List.of(ana, carlos));
        when(habilidadeRepository.listarTodos()).thenReturn(List.of(javaSkill, designSkill));
        when(habilidadeRepository.buscarPorId(1)).thenReturn(javaSkill);
        when(habilidadeRepository.buscarPorId(2)).thenReturn(designSkill);
        when(habilidadeRepository.contarUsoPorHabilidade(anyInt()))
                .thenReturn(new HabilidadeRepository.MapSqlStats(1, 1));
        when(avaliacaoRepository.listarPorUsuario(anyInt())).thenReturn(List.of());
    }

    @Test
    void rotasProtegidasExigemAutenticacao() throws Exception {
        mockMvc.perform(get("/api/recomendacoes"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/public/resumo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalUsuarios", is(2)))
                .andExpect(jsonPath("$.habilidadesPopulares", hasSize(2)));

        mockMvc.perform(get("/api/habilidades/categorias"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void loginCadastroEPerfilFuncionam() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ana@email.com\",\"senha\":\"123456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario.nome", is("Ana")))
                .andExpect(jsonPath("$.token").isNotEmpty());

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Nova\",\"email\":\"ana@email.com\",\"senha\":\"123456\",\"descricao\":\"Bio\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erro").isNotEmpty());

        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + anaToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email", is("ana@email.com")));

        when(usuarioRepository.atualizar(any())).thenReturn(true);
        mockMvc.perform(put("/api/usuarios/me")
                        .header("Authorization", "Bearer " + anaToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Ana Silva\",\"descricao\":\"Nova bio\"}"))
                .andExpect(status().isOk());

        when(usuarioRepository.adicionarHabilidade(1001, 2, "OFERECE")).thenReturn(true);
        mockMvc.perform(post("/api/usuarios/me/habilidades")
                        .header("Authorization", "Bearer " + anaToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"habilidadeId\":2,\"tipo\":\"OFERECE\"}"))
                .andExpect(status().isCreated());

        when(usuarioRepository.removerHabilidade(1001, 2, "OFERECE")).thenReturn(true);
        mockMvc.perform(delete("/api/usuarios/me/habilidades/2?tipo=OFERECE")
                        .header("Authorization", "Bearer " + anaToken))
                .andExpect(status().isOk());
    }

    @Test
    void recomendacoesEPesquisaDeUsuariosFuncionam() throws Exception {
        RecomendacaoService service = new RecomendacaoService(usuarioRepository);
        var matches = service.recomendarParceirosDetalhado(ana);
        assertEquals(1, matches.size());
        assertEquals("Carlos", matches.get(0).parceiro().getNome());
        assertTrue(matches.get(0).voceEnsina().contains(javaSkill));
        assertTrue(matches.get(0).voceAprende().contains(designSkill));

        mockMvc.perform(get("/api/recomendacoes")
                        .header("Authorization", "Bearer " + anaToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].parceiro.nome", is("Carlos")))
                .andExpect(jsonPath("$[0].voceEnsina[0].nome", is("Java")))
                .andExpect(jsonPath("$[0].voceAprende[0].nome", is("Design")));

        mockMvc.perform(get("/api/usuarios?termo=Carlos")
                        .header("Authorization", "Bearer " + anaToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].compativel", is(true)));
    }

    @Test
    void fluxoSolicitacaoTrocaChatNotificacaoAvaliacao() throws Exception {
        // Proíbe troca consigo mesmo
        mockMvc.perform(post("/api/solicitacoes")
                        .header("Authorization", "Bearer " + anaToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"destinatarioId\":1001,\"habilidadeOferecidaId\":1,\"habilidadeDesejadaId\":2}"))
                .andExpect(status().isBadRequest());

        SolicitacaoTroca solPendente = SolicitacaoTroca.reconstituir(
                10, carlos, ana, designSkill, javaSkill, "PENDENTE", LocalDateTime.now());
        SolicitacaoTroca solAceita = SolicitacaoTroca.reconstituir(
                10, carlos, ana, designSkill, javaSkill, "ACEITA", LocalDateTime.now());
        Troca trocaAndamento = Troca.reconstituir(
                5, solAceita, "EM_ANDAMENTO", LocalDateTime.now(), null);
        Troca trocaConcluida = Troca.reconstituir(
                5, solAceita, "CONCLUIDA", LocalDateTime.now(), LocalDateTime.now());

        when(trocaRepository.buscarSolicitacaoPorId(10)).thenReturn(solPendente, solAceita);
        when(trocaRepository.atualizarSolicitacao(any())).thenReturn(true);
        when(trocaRepository.buscarTrocaPorSolicitacaoId(10)).thenReturn(null);
        when(trocaRepository.salvarTroca(any())).thenReturn(true);
        when(notificacaoRepository.salvar(any())).thenReturn(true);

        mockMvc.perform(patch("/api/solicitacoes/10/responder")
                        .header("Authorization", "Bearer " + anaToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"resposta\":\"ACEITA\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("ACEITA")));

        when(trocaRepository.buscarTrocaPorId(5)).thenReturn(trocaAndamento, trocaConcluida);
        when(trocaRepository.atualizarTroca(any())).thenReturn(true);
        when(avaliacaoRepository.existeAvaliacao(5, 1001)).thenReturn(false);

        mockMvc.perform(patch("/api/trocas/5/status")
                        .header("Authorization", "Bearer " + anaToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CONCLUIDA\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("CONCLUIDA")));

        when(trocaRepository.buscarTrocaPorId(5)).thenReturn(trocaConcluida);
        when(avaliacaoRepository.salvar(any(Avaliacao.class))).thenAnswer(inv -> {
            Avaliacao a = inv.getArgument(0);
            a.definirId(99);
            return true;
        });

        mockMvc.perform(post("/api/avaliacoes")
                        .header("Authorization", "Bearer " + anaToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"trocaId\":5,\"nota\":5.0,\"comentario\":\"Excelente troca!\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nota", is(5.0)))
                .andExpect(jsonPath("$.avaliadoNome", is("Carlos")));

        // Chat bloqueado para quem não tem relação
        when(mensagemRepository.listarIdsParceirosDeConversa(1001)).thenReturn(List.of(1002));
        mockMvc.perform(get("/api/mensagens/conversas/9999")
                        .header("Authorization", "Bearer " + anaToken))
                .andExpect(status().isForbidden());

        when(mensagemRepository.salvar(any(Mensagem.class))).thenAnswer(inv -> {
            Mensagem m = inv.getArgument(0);
            m.definirId(77);
            return true;
        });

        mockMvc.perform(post("/api/mensagens")
                        .header("Authorization", "Bearer " + anaToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"destinatarioId\":1002,\"conteudo\":\"Vamos agendar nossa aula?\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.conteudo", is("Vamos agendar nossa aula?")));

        NotificacaoTroca notif = new NotificacaoTroca(12, ana);
        when(notificacaoRepository.listarPorUsuario(1001)).thenReturn(List.of(notif));
        when(notificacaoRepository.buscarPorId(12)).thenReturn(notif);
        when(notificacaoRepository.marcarComoLida(eq(12))).thenReturn(true);

        mockMvc.perform(get("/api/notificacoes")
                        .header("Authorization", "Bearer " + anaToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(patch("/api/notificacoes/12/lida")
                        .header("Authorization", "Bearer " + anaToken))
                .andExpect(status().isOk());

        Mockito.verify(notificacaoRepository).marcarComoLida(12);
    }
}

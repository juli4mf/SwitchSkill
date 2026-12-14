package switchskillbackend.controller;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import switchskillbackend.dto.ApiDtos.ChangePasswordRequest;
import switchskillbackend.dto.ApiDtos.NotificacaoDto;
import switchskillbackend.dto.ApiDtos.UpdateProfileRequest;
import switchskillbackend.dto.ApiDtos.UserSkillRequest;
import switchskillbackend.dto.ApiDtos.UsuarioResumoDto;
import switchskillbackend.exception.HabilidadeInvalidaException;
import switchskillbackend.exception.UsuarioInvalidoException;
import switchskillbackend.model.SolicitacaoTroca;
import switchskillbackend.model.Troca;
import switchskillbackend.model.Usuario;
import switchskillbackend.service.AvaliacaoService;
import switchskillbackend.service.MensagemService;
import switchskillbackend.service.NotificacaoService;
import switchskillbackend.service.RecomendacaoService;
import switchskillbackend.service.TrocaService;
import switchskillbackend.service.UsuarioService;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;
    private final AvaliacaoService avaliacaoService;
    private final RecomendacaoService recomendacaoService;
    private final TrocaService trocaService;
    private final NotificacaoService notificacaoService;
    private final MensagemService mensagemService;

    public UsuarioController(UsuarioService usuarioService,
                             AvaliacaoService avaliacaoService,
                             RecomendacaoService recomendacaoService,
                             TrocaService trocaService,
                             NotificacaoService notificacaoService,
                             MensagemService mensagemService) {
        this.usuarioService = usuarioService;
        this.avaliacaoService = avaliacaoService;
        this.recomendacaoService = recomendacaoService;
        this.trocaService = trocaService;
        this.notificacaoService = notificacaoService;
        this.mensagemService = mensagemService;
    }

    @GetMapping
    public List<UsuarioResumoDto> pesquisarUsuarios(
            HttpServletRequest request,
            @RequestParam(required = false) String termo,
            @RequestParam(required = false) Integer habilidadeId,
            @RequestParam(required = false) String categoria,
            @RequestParam(required = false, defaultValue = "false") boolean apenasCompativeis)
            throws UsuarioInvalidoException {
        int authId = ControllerSupport.getAuthUserId(request);
        Usuario logado = usuarioService.buscarUsuarioPorId(authId);

        Set<Integer> idsCompativeis = recomendacaoService.recomendarParceirosDetalhado(logado).stream()
                .map(m -> m.parceiro().getId())
                .collect(Collectors.toSet());

        return usuarioService.pesquisarUsuarios(termo, habilidadeId, categoria).stream()
                .filter(u -> u.getId() != authId)
                .filter(u -> !apenasCompativeis || idsCompativeis.contains(u.getId()))
                .map(u -> converterResumo(u, false, idsCompativeis.contains(u.getId())))
                .toList();
    }

    @GetMapping("/{id}")
    public UsuarioResumoDto buscarPorId(HttpServletRequest request, @PathVariable int id)
            throws UsuarioInvalidoException {
        int authId = ControllerSupport.getAuthUserId(request);
        Usuario alvo = usuarioService.buscarUsuarioPorId(id);
        boolean mesmoUsuario = alvo.getId() == authId;

        boolean compativel = false;
        if (!mesmoUsuario) {
            Usuario logado = usuarioService.buscarUsuarioPorId(authId);
            compativel = recomendacaoService.recomendarParceirosDetalhado(logado).stream()
                    .anyMatch(m -> m.parceiro().getId() == alvo.getId());
        }

        return converterResumo(alvo, mesmoUsuario, compativel);
    }

    @PutMapping("/me")
    public UsuarioResumoDto atualizarMeuPerfil(HttpServletRequest request,
                                               @RequestBody UpdateProfileRequest body)
            throws UsuarioInvalidoException {
        if (body == null) {
            throw new UsuarioInvalidoException("Dados do perfil não informados.");
        }
        int authId = ControllerSupport.getAuthUserId(request);
        Usuario atualizado = usuarioService.atualizarDadosPerfil(authId, body.nome(), body.descricao());
        return converterResumo(atualizado, true, false);
    }

    @PutMapping("/me/senha")
    public Map<String, String> alterarMinhaSenha(HttpServletRequest request,
                                                 @RequestBody ChangePasswordRequest body)
            throws UsuarioInvalidoException {
        if (body == null) {
            throw new UsuarioInvalidoException("Informe a senha atual e a nova senha.");
        }
        int authId = ControllerSupport.getAuthUserId(request);
        usuarioService.alterarSenha(authId, body.senhaAtual(), body.novaSenha());
        return Map.of("mensagem", "Senha alterada com sucesso.");
    }

    @PostMapping("/me/habilidades")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResumoDto adicionarHabilidade(HttpServletRequest request,
                                                @RequestBody UserSkillRequest body)
            throws UsuarioInvalidoException, HabilidadeInvalidaException {
        if (body == null || body.habilidadeId() == null) {
            throw new HabilidadeInvalidaException("Informe a habilidade a ser adicionada.");
        }
        int authId = ControllerSupport.getAuthUserId(request);
        Usuario atualizado = usuarioService.adicionarHabilidade(authId, body.habilidadeId(), body.tipo());
        return converterResumo(atualizado, true, false);
    }

    @DeleteMapping("/me/habilidades/{habilidadeId}")
    public UsuarioResumoDto removerHabilidade(HttpServletRequest request,
                                              @PathVariable int habilidadeId,
                                              @RequestParam String tipo)
            throws UsuarioInvalidoException, HabilidadeInvalidaException {
        int authId = ControllerSupport.getAuthUserId(request);
        Usuario atualizado = usuarioService.removerHabilidade(authId, habilidadeId, tipo);
        return converterResumo(atualizado, true, false);
    }

    @GetMapping("/me/dashboard")
    public Map<String, Object> obterDashboard(HttpServletRequest request) throws UsuarioInvalidoException {
        int authId = ControllerSupport.getAuthUserId(request);
        Usuario usuario = usuarioService.buscarUsuarioPorId(authId);

        List<SolicitacaoTroca> solicitacoes = trocaService.listarSolicitacoesPorUsuario(authId);
        long solicitacoesRecebidas = solicitacoes.stream()
                .filter(s -> s.getDestinatario().getId() == authId && "PENDENTE".equalsIgnoreCase(s.getStatus()))
                .count();
        long solicitacoesRecebidasTotal = solicitacoes.stream()
                .filter(s -> s.getDestinatario().getId() == authId)
                .count();
        long solicitacoesEnviadas = solicitacoes.stream()
                .filter(s -> s.getSolicitante().getId() == authId)
                .count();

        List<Troca> trocas = trocaService.listarHistoricoPorUsuario(authId);
        long trocasEmAndamento = trocas.stream()
                .filter(t -> "EM_ANDAMENTO".equalsIgnoreCase(t.getStatus()))
                .count();
        long trocasConcluidas = trocas.stream()
                .filter(t -> "CONCLUIDA".equalsIgnoreCase(t.getStatus()))
                .count();

        int parceirosCompativeis = recomendacaoService.recomendarParceirosDetalhado(usuario).size();
        int mensagensNaoLidas = mensagemService.listarNaoLidasPorUsuario(authId).size();
        int notificacoesNaoLidas = notificacaoService.listarNaoLidasPorUsuario(authId).size();

        List<NotificacaoDto> notificacoesRecentes = notificacaoService.listarPorUsuario(authId).stream()
                .limit(5)
                .map(NotificacaoDto::from)
                .toList();

        return Map.ofEntries(
                Map.entry("usuario", converterResumo(usuario, true, false)),
                Map.entry("habilidadesOferecidas", usuario.getHabilidadesOferecidas().size()),
                Map.entry("habilidadesDesejadas", usuario.getHabilidadesDesejadas().size()),
                Map.entry("solicitacoesRecebidasPendentes", solicitacoesRecebidas),
                Map.entry("solicitacoesRecebidas", solicitacoesRecebidasTotal),
                Map.entry("solicitacoesEnviadas", solicitacoesEnviadas),
                Map.entry("trocasEmAndamento", trocasEmAndamento),
                Map.entry("trocasConcluidas", trocasConcluidas),
                Map.entry("parceirosCompativeis", parceirosCompativeis),
                Map.entry("mensagensNaoLidas", mensagensNaoLidas),
                Map.entry("notificacoesNaoLidas", notificacoesNaoLidas),
                Map.entry("notificacoesRecentes", notificacoesRecentes)
        );
    }

    private UsuarioResumoDto converterResumo(Usuario u, boolean incluirEmail, boolean compativel) {
        int qtd = avaliacaoService.listarAvaliacoesPorUsuario(u.getId()).size();
        double media = avaliacaoService.calcularReputacao(u.getId());
        return UsuarioResumoDto.from(u, incluirEmail, media, qtd, compativel);
    }
}

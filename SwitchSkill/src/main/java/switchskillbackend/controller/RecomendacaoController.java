package switchskillbackend.controller;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import switchskillbackend.dto.ApiDtos.HabilidadeDto;
import switchskillbackend.dto.ApiDtos.RecomendacaoDto;
import switchskillbackend.dto.ApiDtos.UsuarioResumoDto;
import switchskillbackend.exception.UsuarioInvalidoException;
import switchskillbackend.model.Usuario;
import switchskillbackend.service.AvaliacaoService;
import switchskillbackend.service.RecomendacaoService;
import switchskillbackend.service.UsuarioService;

@RestController
@RequestMapping("/api/recomendacoes")
public class RecomendacaoController {

    private final RecomendacaoService recomendacaoService;
    private final UsuarioService usuarioService;
    private final AvaliacaoService avaliacaoService;

    public RecomendacaoController(RecomendacaoService recomendacaoService,
                                  UsuarioService usuarioService,
                                  AvaliacaoService avaliacaoService) {
        this.recomendacaoService = recomendacaoService;
        this.usuarioService = usuarioService;
        this.avaliacaoService = avaliacaoService;
    }

    @GetMapping
    public List<RecomendacaoDto> listarRecomendacoes(HttpServletRequest request) throws UsuarioInvalidoException {
        int authId = ControllerSupport.getAuthUserId(request);
        Usuario logado = usuarioService.buscarUsuarioPorId(authId);

        return recomendacaoService.recomendarParceirosDetalhado(logado).stream()
                .map(match -> {
                    Usuario parceiro = match.parceiro();
                    int totalAval = avaliacaoService.listarAvaliacoesPorUsuario(parceiro.getId()).size();
                    double media = avaliacaoService.calcularReputacao(parceiro.getId());
                    UsuarioResumoDto parceiroDto = UsuarioResumoDto.from(parceiro, false, media, totalAval, true);
                    return new RecomendacaoDto(
                            parceiroDto,
                            match.voceEnsina().stream().map(HabilidadeDto::from).toList(),
                            match.voceAprende().stream().map(HabilidadeDto::from).toList(),
                            match.pontuacao()
                    );
                })
                .toList();
    }
}

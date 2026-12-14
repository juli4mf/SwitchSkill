package switchskillbackend.controller;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import switchskillbackend.dto.ApiDtos.AvaliacaoDto;
import switchskillbackend.dto.ApiDtos.CreateAvaliacaoRequest;
import switchskillbackend.exception.AvaliacaoInvalidaException;
import switchskillbackend.exception.TrocaInvalidaException;
import switchskillbackend.exception.UsuarioInvalidoException;
import switchskillbackend.model.Avaliacao;
import switchskillbackend.service.AvaliacaoService;

@RestController
@RequestMapping("/api/avaliacoes")
public class AvaliacaoController {

    private final AvaliacaoService avaliacaoService;

    public AvaliacaoController(AvaliacaoService avaliacaoService) {
        this.avaliacaoService = avaliacaoService;
    }

    @GetMapping("/usuario/{usuarioId}")
    public List<AvaliacaoDto> listarPorUsuario(@PathVariable int usuarioId) {
        return avaliacaoService.listarAvaliacoesPorUsuario(usuarioId).stream()
                .map(AvaliacaoDto::from)
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AvaliacaoDto criar(HttpServletRequest request, @RequestBody CreateAvaliacaoRequest body)
            throws AvaliacaoInvalidaException, TrocaInvalidaException, UsuarioInvalidoException {
        if (body == null || body.trocaId() == null || body.nota() == null) {
            throw new AvaliacaoInvalidaException("Informe a troca e a nota da avaliação (1.0 a 5.0).");
        }
        int authId = ControllerSupport.getAuthUserId(request);
        Avaliacao criada = avaliacaoService.avaliarTroca(
                body.trocaId(),
                authId,
                body.nota(),
                body.comentario()
        );
        return AvaliacaoDto.from(criada);
    }
}

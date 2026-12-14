package switchskillbackend.controller;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import switchskillbackend.dto.ApiDtos.CreateSolicitacaoRequest;
import switchskillbackend.dto.ApiDtos.ResponderSolicitacaoRequest;
import switchskillbackend.dto.ApiDtos.SolicitacaoDto;
import switchskillbackend.exception.HabilidadeInvalidaException;
import switchskillbackend.exception.SolicitacaoInvalidaException;
import switchskillbackend.exception.TrocaInvalidaException;
import switchskillbackend.exception.UsuarioInvalidoException;
import switchskillbackend.model.SolicitacaoTroca;
import switchskillbackend.service.TrocaService;

@RestController
@RequestMapping("/api/solicitacoes")
public class SolicitacaoController {

    private final TrocaService trocaService;

    public SolicitacaoController(TrocaService trocaService) {
        this.trocaService = trocaService;
    }

    @GetMapping
    public List<SolicitacaoDto> listar(HttpServletRequest request,
                                       @RequestParam(required = false, defaultValue = "todas") String tipo) {
        int authId = ControllerSupport.getAuthUserId(request);
        String filtro = tipo != null ? tipo.trim().toLowerCase() : "todas";

        return trocaService.listarSolicitacoesPorUsuario(authId).stream()
                .filter(s -> {
                    if ("recebidas".equals(filtro)) {
                        return s.getDestinatario().getId() == authId;
                    }
                    if ("enviadas".equals(filtro)) {
                        return s.getSolicitante().getId() == authId;
                    }
                    return true;
                })
                .map(SolicitacaoDto::from)
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SolicitacaoDto criar(HttpServletRequest request,
                                @RequestBody CreateSolicitacaoRequest body)
            throws SolicitacaoInvalidaException, UsuarioInvalidoException, HabilidadeInvalidaException {
        if (body == null || body.destinatarioId() == null
                || body.habilidadeOferecidaId() == null || body.habilidadeDesejadaId() == null) {
            throw new SolicitacaoInvalidaException("Informe o destinatário e as duas habilidades da troca.");
        }
        int authId = ControllerSupport.getAuthUserId(request);
        SolicitacaoTroca criada = trocaService.criarSolicitacao(
                authId,
                body.destinatarioId(),
                body.habilidadeOferecidaId(),
                body.habilidadeDesejadaId()
        );
        return SolicitacaoDto.from(criada);
    }

    @PatchMapping("/{id}/responder")
    public SolicitacaoDto responder(HttpServletRequest request,
                                    @PathVariable int id,
                                    @RequestBody ResponderSolicitacaoRequest body)
            throws SolicitacaoInvalidaException, TrocaInvalidaException {
        if (body == null || body.resposta() == null) {
            throw new SolicitacaoInvalidaException("Informe a resposta (ACEITA ou RECUSADA).");
        }
        int authId = ControllerSupport.getAuthUserId(request);
        SolicitacaoTroca atualizada = trocaService.responderSolicitacao(id, authId, body.resposta());
        return SolicitacaoDto.from(atualizada);
    }
}

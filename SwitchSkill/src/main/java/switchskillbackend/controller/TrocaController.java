package switchskillbackend.controller;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import switchskillbackend.dto.ApiDtos.TrocaDto;
import switchskillbackend.dto.ApiDtos.UpdateTrocaStatusRequest;
import switchskillbackend.exception.TrocaInvalidaException;
import switchskillbackend.model.SolicitacaoTroca;
import switchskillbackend.model.Troca;
import switchskillbackend.service.AvaliacaoService;
import switchskillbackend.service.TrocaService;

@RestController
@RequestMapping("/api/trocas")
public class TrocaController {

    private final TrocaService trocaService;
    private final AvaliacaoService avaliacaoService;

    public TrocaController(TrocaService trocaService, AvaliacaoService avaliacaoService) {
        this.trocaService = trocaService;
        this.avaliacaoService = avaliacaoService;
    }

    @GetMapping
    public List<TrocaDto> listar(HttpServletRequest request,
                                 @RequestParam(required = false) String status) {
        int authId = ControllerSupport.getAuthUserId(request);
        String filtroStatus = status != null ? status.trim().toUpperCase() : "";

        return trocaService.listarHistoricoPorUsuario(authId).stream()
                .filter(t -> filtroStatus.isEmpty() || filtroStatus.equalsIgnoreCase(t.getStatus()))
                .map(t -> TrocaDto.from(t, avaliacaoService.jaAvaliouTroca(t.getId(), authId)))
                .toList();
    }

    @GetMapping("/{id}")
    public TrocaDto buscarPorId(HttpServletRequest request, @PathVariable int id) throws TrocaInvalidaException {
        int authId = ControllerSupport.getAuthUserId(request);
        Troca troca = trocaService.buscarTrocaPorId(id);
        SolicitacaoTroca st = troca.getSolicitacao();
        if (st.getSolicitante().getId() != authId && st.getDestinatario().getId() != authId) {
            throw new SecurityException("Você não participa desta troca.");
        }
        return TrocaDto.from(troca, avaliacaoService.jaAvaliouTroca(troca.getId(), authId));
    }

    @PatchMapping("/{id}/status")
    public TrocaDto atualizarStatus(HttpServletRequest request,
                                    @PathVariable int id,
                                    @RequestBody UpdateTrocaStatusRequest body) throws TrocaInvalidaException {
        if (body == null || body.status() == null) {
            throw new TrocaInvalidaException("Informe o novo status da troca (CONCLUIDA ou CANCELADA).");
        }
        int authId = ControllerSupport.getAuthUserId(request);
        Troca atualizada = trocaService.atualizarStatusTroca(id, authId, body.status());
        return TrocaDto.from(atualizada, avaliacaoService.jaAvaliouTroca(atualizada.getId(), authId));
    }
}

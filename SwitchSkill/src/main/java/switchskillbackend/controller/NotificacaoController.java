package switchskillbackend.controller;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import switchskillbackend.dto.ApiDtos.NotificacaoDto;
import switchskillbackend.exception.NotificacaoInvalidaException;
import switchskillbackend.service.NotificacaoService;

@RestController
@RequestMapping("/api/notificacoes")
public class NotificacaoController {

    private final NotificacaoService notificacaoService;

    public NotificacaoController(NotificacaoService notificacaoService) {
        this.notificacaoService = notificacaoService;
    }

    @GetMapping
    public List<NotificacaoDto> listar(HttpServletRequest request) {
        int authId = ControllerSupport.getAuthUserId(request);
        return notificacaoService.listarPorUsuario(authId).stream()
                .map(NotificacaoDto::from)
                .toList();
    }

    @GetMapping("/nao-lidas")
    public List<NotificacaoDto> listarNaoLidas(HttpServletRequest request) {
        int authId = ControllerSupport.getAuthUserId(request);
        return notificacaoService.listarNaoLidasPorUsuario(authId).stream()
                .map(NotificacaoDto::from)
                .toList();
    }

    @PatchMapping("/{id}/lida")
    public Map<String, String> marcarComoLida(HttpServletRequest request, @PathVariable int id)
            throws NotificacaoInvalidaException {
        int authId = ControllerSupport.getAuthUserId(request);
        notificacaoService.marcarComoLidaDoUsuario(id, authId);
        return Map.of("mensagem", "Notificação marcada como lida.");
    }

    @PatchMapping("/todas-lidas")
    public Map<String, Object> marcarTodasComoLidas(HttpServletRequest request) {
        int authId = ControllerSupport.getAuthUserId(request);
        int atualizadas = notificacaoService.marcarTodasComoLidas(authId);
        return Map.of(
                "mensagem", "Notificações marcadas como lidas.",
                "quantidadeAtualizada", atualizadas
        );
    }
}

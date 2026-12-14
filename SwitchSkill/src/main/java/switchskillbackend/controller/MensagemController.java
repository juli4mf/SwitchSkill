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
import switchskillbackend.dto.ApiDtos.ConversaResumoDto;
import switchskillbackend.dto.ApiDtos.MensagemDto;
import switchskillbackend.dto.ApiDtos.SendMessageRequest;
import switchskillbackend.exception.MensagemInvalidaException;
import switchskillbackend.exception.UsuarioInvalidoException;
import switchskillbackend.model.Mensagem;
import switchskillbackend.service.MensagemService;

@RestController
@RequestMapping("/api/mensagens")
public class MensagemController {

    private final MensagemService mensagemService;

    public MensagemController(MensagemService mensagemService) {
        this.mensagemService = mensagemService;
    }

    @GetMapping("/conversas")
    public List<ConversaResumoDto> listarConversas(HttpServletRequest request) {
        int authId = ControllerSupport.getAuthUserId(request);
        return mensagemService.listarConversasDoUsuario(authId).stream()
                .map(c -> new ConversaResumoDto(
                        c.parceiro().getId(),
                        c.parceiro().getNome(),
                        c.parceiro().getDescricao(),
                        c.ultimaMensagem() != null ? c.ultimaMensagem().getConteudo() : null,
                        c.ultimaMensagem() != null ? c.ultimaMensagem().getDataEnvio() : null,
                        c.naoLidas()
                ))
                .toList();
    }

    @GetMapping("/conversas/{parceiroId}")
    public List<MensagemDto> abrirConversa(HttpServletRequest request, @PathVariable int parceiroId) {
        int authId = ControllerSupport.getAuthUserId(request);
        return mensagemService.abrirConversa(authId, parceiroId).stream()
                .map(MensagemDto::from)
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MensagemDto enviar(HttpServletRequest request, @RequestBody SendMessageRequest body)
            throws MensagemInvalidaException, UsuarioInvalidoException {
        if (body == null || body.destinatarioId() == null) {
            throw new MensagemInvalidaException("Informe o destinatário da mensagem.");
        }
        int authId = ControllerSupport.getAuthUserId(request);
        Mensagem enviada = mensagemService.enviarMensagem(authId, body.destinatarioId(), body.conteudo());
        return MensagemDto.from(enviada);
    }

    @GetMapping("/nao-lidas")
    public List<MensagemDto> listarNaoLidas(HttpServletRequest request) {
        int authId = ControllerSupport.getAuthUserId(request);
        return mensagemService.listarNaoLidasPorUsuario(authId).stream()
                .map(MensagemDto::from)
                .toList();
    }
}

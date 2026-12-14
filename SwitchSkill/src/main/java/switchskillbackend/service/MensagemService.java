package switchskillbackend.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import switchskillbackend.exception.MensagemInvalidaException;
import switchskillbackend.exception.NotificacaoInvalidaException;
import switchskillbackend.exception.UsuarioInvalidoException;
import switchskillbackend.model.Mensagem;
import switchskillbackend.model.NotificacaoMensagem;
import switchskillbackend.model.Usuario;
import switchskillbackend.repository.MensagemRepository;
import switchskillbackend.repository.NotificacaoRepository;
import switchskillbackend.repository.UsuarioRepository;

@Service
public class MensagemService {

    private final MensagemRepository mensagemRepository;
    private final UsuarioRepository usuarioRepository;
    private final NotificacaoRepository notificacaoRepository;

    public MensagemService(MensagemRepository mensagemRepository) {
        this(mensagemRepository, null, null);
    }

    @Autowired
    public MensagemService(MensagemRepository mensagemRepository,
                           UsuarioRepository usuarioRepository,
                           NotificacaoRepository notificacaoRepository) {
        if (mensagemRepository == null) {
            throw new IllegalArgumentException("Repositório inválido!");
        }
        this.mensagemRepository = mensagemRepository;
        this.usuarioRepository = usuarioRepository;
        this.notificacaoRepository = notificacaoRepository;
    }

    public void enviarMensagem(Mensagem mensagem) throws MensagemInvalidaException {
        if (mensagem == null) {
            throw new MensagemInvalidaException("Mensagem vazia!");
        }
        if (!mensagemRepository.salvar(mensagem)) {
            throw new MensagemInvalidaException("Não foi possível enviar a mensagem!");
        }
        if (notificacaoRepository != null) {
            try {
                String texto = "Nova mensagem de " + mensagem.getRemetente().getNome() + ".";
                notificacaoRepository.salvar(new NotificacaoMensagem(
                        mensagem.getDestinatario(), mensagem.getId(), texto));
            } catch (NotificacaoInvalidaException ignored) {
            }
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public Mensagem enviarMensagem(int remetenteId, int destinatarioId, String conteudo)
            throws MensagemInvalidaException, UsuarioInvalidoException {
        if (usuarioRepository == null) {
            throw new IllegalStateException("Repositório de usuário não configurado.");
        }
        Usuario remetente = usuarioRepository.buscarPorId(remetenteId);
        Usuario destinatario = usuarioRepository.buscarPorId(destinatarioId);
        if (remetente == null || destinatario == null) {
            throw new UsuarioInvalidoException("Usuário destinatário não encontrado.");
        }

        // Garante que há uma relação de troca/solicitação ou conversa prévia entre os participantes
        List<Integer> parceirosPermitidos = mensagemRepository.listarIdsParceirosDeConversa(remetenteId);
        if (!parceirosPermitidos.contains(destinatarioId)) {
            throw new SecurityException("Você só pode conversar com usuários com quem possui uma solicitação ou troca.");
        }

        Mensagem mensagem = new Mensagem(remetente, destinatario, conteudo);
        enviarMensagem(mensagem);
        return mensagem;
    }

    public List<Mensagem> listarConversa(int idUsuario1, int idUsuario2) {
        if (idUsuario1 <= 0 || idUsuario2 <= 0 || idUsuario1 == idUsuario2) {
            return new ArrayList<>();
        }
        return mensagemRepository.listarConversa(idUsuario1, idUsuario2);
    }

    @Transactional(rollbackFor = Exception.class)
    public List<Mensagem> abrirConversa(int usuarioLogadoId, int parceiroId) {
        if (usuarioLogadoId <= 0 || parceiroId <= 0 || usuarioLogadoId == parceiroId) {
            return List.of();
        }
        List<Integer> parceirosPermitidos = mensagemRepository.listarIdsParceirosDeConversa(usuarioLogadoId);
        if (!parceirosPermitidos.contains(parceiroId)) {
            throw new SecurityException("Você não tem permissão para acessar esta conversa.");
        }
        mensagemRepository.marcarConversaComoLida(usuarioLogadoId, parceiroId);
        return mensagemRepository.listarConversa(usuarioLogadoId, parceiroId);
    }

    public List<ConversaResumo> listarConversasDoUsuario(int usuarioId) {
        if (usuarioRepository == null || usuarioId <= 0) {
            return List.of();
        }
        List<Integer> parceirosIds = mensagemRepository.listarIdsParceirosDeConversa(usuarioId);
        List<ConversaResumo> resumos = new ArrayList<>();

        for (Integer pid : parceirosIds) {
            Usuario parceiro = usuarioRepository.buscarPorId(pid);
            if (parceiro == null) {
                continue;
            }
            List<Mensagem> historico = mensagemRepository.listarConversa(usuarioId, pid);
            Mensagem ultima = historico.isEmpty() ? null : historico.get(historico.size() - 1);
            long naoLidas = historico.stream()
                    .filter(m -> m.getDestinatario().getId() == usuarioId && !m.isLida())
                    .count();
            resumos.add(new ConversaResumo(parceiro, ultima, naoLidas));
        }

        resumos.sort(Comparator.comparing(
                (ConversaResumo c) -> c.ultimaMensagem() != null ? c.ultimaMensagem().getDataEnvio() : null,
                Comparator.nullsLast(Comparator.reverseOrder())
        ));
        return resumos;
    }

    public List<Mensagem> listarTodas() {
        return mensagemRepository.listarTodas();
    }

    public List<Mensagem> listarNaoLidasPorUsuario(int idUsuario) {
        if (idUsuario <= 0) {
            return new ArrayList<>();
        }
        return mensagemRepository.listarNaoLidasPorUsuario(idUsuario);
    }

    public void marcarComoLida(int idMensagem) throws MensagemInvalidaException {
        if (idMensagem <= 0) {
            throw new MensagemInvalidaException("ID inválido!");
        }
        if (!mensagemRepository.marcarComoLida(idMensagem)) {
            throw new MensagemInvalidaException("Mensagem não encontrada!");
        }
    }

    public record ConversaResumo(Usuario parceiro, Mensagem ultimaMensagem, long naoLidas) {
    }
}

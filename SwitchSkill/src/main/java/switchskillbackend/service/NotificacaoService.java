package switchskillbackend.service;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import switchskillbackend.exception.NotificacaoInvalidaException;
import switchskillbackend.model.Notificacao;
import switchskillbackend.repository.NotificacaoRepository;

@Service
public class NotificacaoService {

    private final NotificacaoRepository notificacaoRepository;

    @Autowired
    public NotificacaoService(NotificacaoRepository notificacaoRepository) {
        if (notificacaoRepository == null) {
            throw new IllegalArgumentException("Repositório inválido!");
        }
        this.notificacaoRepository = notificacaoRepository;
    }

    public void cadastrarNotificacao(Notificacao notificacao) throws NotificacaoInvalidaException {
        if (notificacao == null) {
            throw new NotificacaoInvalidaException("Notificação inválida!");
        }
        if (!notificacaoRepository.salvar(notificacao)) {
            throw new NotificacaoInvalidaException("Não foi possível cadastrar a notificação!");
        }
    }

    public List<Notificacao> listarPorUsuario(int idUsuario) {
        if (idUsuario <= 0) {
            return List.of();
        }
        return notificacaoRepository.listarPorUsuario(idUsuario);
    }

    public List<Notificacao> listarTodas() {
        return notificacaoRepository.listarTodas();
    }

    public void marcarComoLida(int idNotificacao) throws NotificacaoInvalidaException {
        if (idNotificacao <= 0) {
            throw new NotificacaoInvalidaException("ID inválido!");
        }
        if (!notificacaoRepository.marcarComoLida(idNotificacao)) {
            throw new NotificacaoInvalidaException("Notificação não foi encontrada!");
        }
    }

    public void marcarComoLidaDoUsuario(int idNotificacao, int usuarioId) throws NotificacaoInvalidaException {
        if (idNotificacao <= 0) {
            throw new NotificacaoInvalidaException("ID inválido!");
        }
        Notificacao notif = notificacaoRepository.buscarPorId(idNotificacao);
        if (notif == null) {
            throw new NotificacaoInvalidaException("Notificação não foi encontrada!");
        }
        if (notif.getDestinatario().getId() != usuarioId) {
            throw new SecurityException("Você não pode alterar notificações de outro usuário.");
        }
        notificacaoRepository.marcarComoLida(idNotificacao);
    }

    public int marcarTodasComoLidas(int usuarioId) {
        return notificacaoRepository.marcarTodasComoLidas(usuarioId);
    }

    public List<Notificacao> listarNaoLidasPorUsuario(int idUsuario) {
        if (idUsuario <= 0) {
            return List.of();
        }
        return notificacaoRepository.listarNaoLidasPorUsuario(idUsuario);
    }
}

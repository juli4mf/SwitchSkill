package switchskillbackend.model;

import switchskillbackend.exception.NotificacaoInvalidaException;

public class NotificacaoAvaliacao extends Notificacao {

    public NotificacaoAvaliacao(Usuario destinatario) throws NotificacaoInvalidaException {
        super(destinatario);
    }

    public NotificacaoAvaliacao(Usuario destinatario, Integer referenciaId, String mensagem)
            throws NotificacaoInvalidaException {
        super(destinatario);
        setReferenciaId(referenciaId);
        setMensagemPersonalizada(mensagem);
    }

    public NotificacaoAvaliacao(int id, Usuario destinatario) throws NotificacaoInvalidaException {
        super(id, destinatario);
    }

    @Override
    public String getTipo() {
        return "AVALIACAO";
    }

    @Override
    public String gerarMensagem() {
        return "Você recebeu uma nova avaliação!";
    }
}

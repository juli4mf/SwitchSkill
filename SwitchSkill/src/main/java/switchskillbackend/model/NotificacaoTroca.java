package switchskillbackend.model;

import switchskillbackend.exception.NotificacaoInvalidaException;

public class NotificacaoTroca extends Notificacao {

    public NotificacaoTroca(Usuario destinatario) throws NotificacaoInvalidaException {
        super(destinatario);
    }

    public NotificacaoTroca(Usuario destinatario, Integer referenciaId, String mensagem)
            throws NotificacaoInvalidaException {
        super(destinatario);
        setReferenciaId(referenciaId);
        setMensagemPersonalizada(mensagem);
    }

    public NotificacaoTroca(int id, Usuario destinatario) throws NotificacaoInvalidaException {
        super(id, destinatario);
    }

    @Override
    public String getTipo() {
        return "TROCA";
    }

    @Override
    public String gerarMensagem() {
        return "Você recebeu uma nova atualização de troca!";
    }
}

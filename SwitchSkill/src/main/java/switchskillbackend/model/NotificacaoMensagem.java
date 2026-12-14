package switchskillbackend.model;

import switchskillbackend.exception.NotificacaoInvalidaException;

public class NotificacaoMensagem extends Notificacao {

    public NotificacaoMensagem(Usuario destinatario) throws NotificacaoInvalidaException {
        super(destinatario);
    }

    public NotificacaoMensagem(Usuario destinatario, Integer referenciaId, String mensagem)
            throws NotificacaoInvalidaException {
        super(destinatario);
        setReferenciaId(referenciaId);
        setMensagemPersonalizada(mensagem);
    }

    public NotificacaoMensagem(int id, Usuario destinatario) throws NotificacaoInvalidaException {
        super(id, destinatario);
    }

    @Override
    public String getTipo() {
        return "MENSAGEM";
    }

    @Override
    public String gerarMensagem() {
        return "Você recebeu uma nova mensagem!";
    }
}

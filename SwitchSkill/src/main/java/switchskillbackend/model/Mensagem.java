package switchskillbackend.model;

import java.time.LocalDateTime;
import switchskillbackend.exception.MensagemInvalidaException;

public class Mensagem {
    private int id;
    private Usuario remetente;
    private Usuario destinatario;
    private String conteudo;
    private LocalDateTime dataEnvio;
    private boolean lida;

    public Mensagem(Usuario remetente, Usuario destinatario, String conteudo) throws MensagemInvalidaException {
        validar(remetente, destinatario, conteudo);
        this.remetente = remetente;
        this.destinatario = destinatario;
        this.conteudo = conteudo.trim();
        this.dataEnvio = LocalDateTime.now();
        this.lida = false;
    }

    public Mensagem(int id, Usuario remetente, Usuario destinatario, String conteudo) throws MensagemInvalidaException {
        this(remetente, destinatario, conteudo);
        if (id <= 0) {
            throw new MensagemInvalidaException("ID inválido!");
        }
        this.id = id;
    }

    public static Mensagem reconstituir(int id, Usuario remetente, Usuario destinatario,
                                        String conteudo, LocalDateTime dataEnvio, boolean lida)
            throws MensagemInvalidaException {
        Mensagem m = new Mensagem(id, remetente, destinatario, conteudo);
        m.dataEnvio = dataEnvio != null ? dataEnvio : LocalDateTime.now();
        m.lida = lida;
        return m;
    }

    private void validar(Usuario remetente, Usuario destinatario, String conteudo) throws MensagemInvalidaException {
        if (remetente == null || destinatario == null) {
            throw new MensagemInvalidaException("Remetente ou destinatário nulos!");
        }
        if (remetente.getId() == destinatario.getId()) {
            throw new MensagemInvalidaException("Usuário não pode enviar mensagem para si mesmo!");
        }
        if (conteudo == null || conteudo.isBlank()) {
            throw new MensagemInvalidaException("Conteúdo da mensagem não pode ser vazio!");
        }
    }

    public int getId() {
        return id;
    }

    public void definirId(int id) {
        if (id > 0 && this.id <= 0) {
            this.id = id;
        }
    }

    public Usuario getRemetente() {
        return remetente;
    }

    public Usuario getDestinatario() {
        return destinatario;
    }

    public String getConteudo() {
        return conteudo;
    }

    public LocalDateTime getDataEnvio() {
        return dataEnvio;
    }

    public void marcarComoLida() {
        lida = true;
    }

    public boolean isLida() {
        return lida;
    }
}

package switchskillbackend.model;

import java.time.LocalDateTime;
import switchskillbackend.exception.NotificacaoInvalidaException;

public abstract class Notificacao {
    private int id;
    private Usuario destinatario;
    private LocalDateTime dataEnvio;
    private boolean lida;
    private Integer referenciaId;
    private String mensagemPersonalizada;

    protected Notificacao(Usuario destinatario) throws NotificacaoInvalidaException {
        if (destinatario == null) {
            throw new NotificacaoInvalidaException("Destinatário vazio!");
        }
        this.destinatario = destinatario;
        this.dataEnvio = LocalDateTime.now();
        this.lida = false;
    }

    public Notificacao(int id, Usuario destinatario) throws NotificacaoInvalidaException {
        this(destinatario);
        if (id <= 0) {
            throw new NotificacaoInvalidaException("ID inválido!");
        }
        this.id = id;
    }

    public int getId() {
        return id;
    }

    public void definirId(int id) {
        if (id > 0 && this.id <= 0) {
            this.id = id;
        }
    }

    public Usuario getDestinatario() {
        return destinatario;
    }

    public LocalDateTime getDataEnvio() {
        return dataEnvio;
    }

    public boolean isLida() {
        return lida;
    }

    public void marcarComoLida() {
        lida = true;
    }

    public Integer getReferenciaId() {
        return referenciaId;
    }

    public void setReferenciaId(Integer referenciaId) {
        this.referenciaId = referenciaId;
    }

    public String getMensagemPersonalizada() {
        return mensagemPersonalizada;
    }

    public void setMensagemPersonalizada(String mensagemPersonalizada) {
        this.mensagemPersonalizada = mensagemPersonalizada;
    }

    public void definirDadosPersistidos(int id, LocalDateTime dataEnvio, boolean lida,
                                        Integer referenciaId, String mensagem) {
        if (id > 0) {
            this.id = id;
        }
        if (dataEnvio != null) {
            this.dataEnvio = dataEnvio;
        }
        this.lida = lida;
        this.referenciaId = referenciaId;
        this.mensagemPersonalizada = mensagem;
    }

    public String obterTextoExibicao() {
        return (mensagemPersonalizada != null && !mensagemPersonalizada.isBlank())
                ? mensagemPersonalizada
                : gerarMensagem();
    }

    public abstract String getTipo();

    public abstract String gerarMensagem();
}

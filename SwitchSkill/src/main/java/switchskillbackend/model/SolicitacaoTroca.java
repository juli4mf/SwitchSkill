package switchskillbackend.model;

import java.time.LocalDateTime;
import switchskillbackend.exception.SolicitacaoInvalidaException;

public class SolicitacaoTroca {
    private int id;
    private Usuario solicitante;
    private Usuario destinatario;
    private Habilidade habilidadeOferecida;
    private Habilidade habilidadeDesejada;
    private String status;
    private LocalDateTime dataSolicitacao;

    /**
     * Construtor para novas solicitações antes da persistência no banco.
     */
    public SolicitacaoTroca(Usuario solicitante, Usuario destinatario,
                            Habilidade habilidadeOferecida, Habilidade habilidadeDesejada)
            throws SolicitacaoInvalidaException {
        validarNovaSolicitacao(solicitante, destinatario, habilidadeOferecida, habilidadeDesejada);
        this.solicitante = solicitante;
        this.destinatario = destinatario;
        this.habilidadeOferecida = habilidadeOferecida;
        this.habilidadeDesejada = habilidadeDesejada;
        this.status = "PENDENTE";
        this.dataSolicitacao = LocalDateTime.now();
    }

    /**
     * Construtor compatível com a assinatura original.
     */
    public SolicitacaoTroca(int id, Usuario solicitante, Usuario destinatario,
                            Habilidade habilidadeOferecida, Habilidade habilidadeDesejada)
            throws SolicitacaoInvalidaException {
        if (id <= 0) {
            throw new SolicitacaoInvalidaException("ID inválido!");
        }
        validarNovaSolicitacao(solicitante, destinatario, habilidadeOferecida, habilidadeDesejada);
        this.id = id;
        this.solicitante = solicitante;
        this.destinatario = destinatario;
        this.habilidadeOferecida = habilidadeOferecida;
        this.habilidadeDesejada = habilidadeDesejada;
        this.status = "PENDENTE";
        this.dataSolicitacao = LocalDateTime.now();
    }

    /**
     * Construtor de reconstituição para registros já persistidos no MySQL.
     */
    public static SolicitacaoTroca reconstituir(int id, Usuario solicitante, Usuario destinatario,
                                                Habilidade habilidadeOferecida, Habilidade habilidadeDesejada,
                                                String status, LocalDateTime dataSolicitacao)
            throws SolicitacaoInvalidaException {
        if (id <= 0 || solicitante == null || destinatario == null
                || habilidadeOferecida == null || habilidadeDesejada == null) {
            throw new SolicitacaoInvalidaException("Dados inválidos ao carregar solicitação!");
        }
        SolicitacaoTroca s = new SolicitacaoTroca();
        s.id = id;
        s.solicitante = solicitante;
        s.destinatario = destinatario;
        s.habilidadeOferecida = habilidadeOferecida;
        s.habilidadeDesejada = habilidadeDesejada;
        s.status = (status != null && !status.isBlank()) ? status.trim().toUpperCase() : "PENDENTE";
        s.dataSolicitacao = dataSolicitacao != null ? dataSolicitacao : LocalDateTime.now();
        return s;
    }

    private SolicitacaoTroca() {
    }

    private void validarNovaSolicitacao(Usuario solicitante, Usuario destinatario,
                                        Habilidade habilidadeOferecida, Habilidade habilidadeDesejada)
            throws SolicitacaoInvalidaException {
        if (solicitante == null) {
            throw new SolicitacaoInvalidaException("Solicitante inválido!");
        }
        if (destinatario == null) {
            throw new SolicitacaoInvalidaException("Destinatário inválido!");
        }
        if (solicitante.getId() == destinatario.getId()) {
            throw new SolicitacaoInvalidaException("Não é permitida troca de usuário para si mesmo.");
        }
        if (habilidadeOferecida == null) {
            throw new SolicitacaoInvalidaException("Habilidade oferecida não pode ser nula!");
        }
        if (habilidadeDesejada == null) {
            throw new SolicitacaoInvalidaException("Habilidade desejada não pode ser nula!");
        }
        if (!solicitante.getHabilidadesOferecidas().contains(habilidadeOferecida)) {
            throw new SolicitacaoInvalidaException("Você precisa ter a habilidade oferecida cadastrada no seu perfil!");
        }
        if (!destinatario.getHabilidadesOferecidas().contains(habilidadeDesejada)) {
            throw new SolicitacaoInvalidaException("O usuário destinatário não oferece a habilidade solicitada!");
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

    public Usuario getSolicitante() {
        return solicitante;
    }

    public Usuario getDestinatario() {
        return destinatario;
    }

    public Habilidade getHabilidadeOferecida() {
        return habilidadeOferecida;
    }

    public Habilidade getHabilidadeDesejada() {
        return habilidadeDesejada;
    }

    public String getStatus() {
        return status;
    }

    public LocalDateTime getDataSolicitacao() {
        return dataSolicitacao;
    }

    public void responderSolicitacao(String resposta) throws SolicitacaoInvalidaException {
        if (!"PENDENTE".equalsIgnoreCase(status)) {
            throw new SolicitacaoInvalidaException("Solicitação já respondida!");
        }
        if (resposta == null || resposta.isBlank()) {
            throw new SolicitacaoInvalidaException("Resposta vazia!");
        }
        String r = resposta.trim().toUpperCase();
        if ("ACEITA".equals(r)) {
            status = "ACEITA";
        } else if ("RECUSADA".equals(r)) {
            status = "RECUSADA";
        } else {
            throw new SolicitacaoInvalidaException("Resposta inválida! Use ACEITA ou RECUSADA.");
        }
    }
}

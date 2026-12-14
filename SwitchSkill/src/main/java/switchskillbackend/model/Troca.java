package switchskillbackend.model;

import java.time.LocalDateTime;
import switchskillbackend.exception.TrocaInvalidaException;

public class Troca {
    private int id;
    private SolicitacaoTroca solicitacao;
    private String status;
    private LocalDateTime dataInicio;
    private LocalDateTime dataConclusao;

    public Troca(SolicitacaoTroca solicitacao) throws TrocaInvalidaException {
        if (solicitacao == null) {
            throw new TrocaInvalidaException("Solicitação inexistente!");
        }
        if (!"ACEITA".equalsIgnoreCase(solicitacao.getStatus())) {
            throw new TrocaInvalidaException("Solicitação ainda não foi aceita.");
        }
        this.solicitacao = solicitacao;
        this.status = "EM_ANDAMENTO";
        this.dataInicio = LocalDateTime.now();
    }

    public Troca(int id, SolicitacaoTroca solicitacao) throws TrocaInvalidaException {
        this(solicitacao);
        if (id <= 0) {
            throw new TrocaInvalidaException("ID inválido!");
        }
        this.id = id;
    }

    public static Troca reconstituir(int id, SolicitacaoTroca solicitacao, String status,
                                     LocalDateTime dataInicio, LocalDateTime dataConclusao)
            throws TrocaInvalidaException {
        if (id <= 0 || solicitacao == null) {
            throw new TrocaInvalidaException("Dados inválidos ao carregar troca!");
        }
        Troca t = new Troca();
        t.id = id;
        t.solicitacao = solicitacao;
        t.status = (status != null && !status.isBlank()) ? status.trim().toUpperCase() : "EM_ANDAMENTO";
        t.dataInicio = dataInicio != null ? dataInicio : LocalDateTime.now();
        t.dataConclusao = dataConclusao;
        return t;
    }

    private Troca() {
    }

    public int getId() {
        return id;
    }

    public void definirId(int id) {
        if (id > 0 && this.id <= 0) {
            this.id = id;
        }
    }

    public SolicitacaoTroca getSolicitanteSolicitacao() {
        return solicitacao;
    }

    public SolicitacaoTroca getSolicitacao() {
        return solicitacao;
    }

    public String getStatus() {
        return status;
    }

    public LocalDateTime getDataInicio() {
        return dataInicio;
    }

    public LocalDateTime getDataConclusao() {
        return dataConclusao;
    }

    public void setStatus(String status) throws TrocaInvalidaException {
        if (status == null || status.isBlank()) {
            throw new TrocaInvalidaException("Status inválido!");
        }

        String normalized = status.trim().toUpperCase();

        if (!(normalized.equals("EM_ANDAMENTO") || normalized.equals("CONCLUIDA") || normalized.equals("CANCELADA"))) {
            throw new TrocaInvalidaException("Status inválido!");
        }

        if (!"EM_ANDAMENTO".equalsIgnoreCase(this.status)) {
            throw new TrocaInvalidaException("Esta troca já foi finalizada e não pode ser alterada.");
        }

        if (normalized.equals("EM_ANDAMENTO")) {
            throw new TrocaInvalidaException("A troca já está em andamento!");
        }

        this.status = normalized;
        this.dataConclusao = LocalDateTime.now();
    }
}

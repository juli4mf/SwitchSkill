package switchskillbackend.model;

import java.time.LocalDateTime;
import switchskillbackend.exception.AvaliacaoInvalidaException;

public class Avaliacao {
    private int id;
    private Usuario avaliador;
    private Usuario avaliado;
    private Troca troca;
    private double nota;
    private String comentario;
    private LocalDateTime dataAvaliacao;

    public Avaliacao(Usuario avaliador, Usuario avaliado, Troca troca, double nota, String comentario)
            throws AvaliacaoInvalidaException {
        validar(avaliador, avaliado, troca, nota);
        this.avaliador = avaliador;
        this.avaliado = avaliado;
        this.troca = troca;
        this.nota = Math.round(nota * 10.0) / 10.0;
        this.comentario = comentario != null ? comentario.trim() : "";
        this.dataAvaliacao = LocalDateTime.now();
    }

    public Avaliacao(int id, Usuario avaliador, Usuario avaliado, Troca troca, double nota, String comentario)
            throws AvaliacaoInvalidaException {
        this(avaliador, avaliado, troca, nota, comentario);
        if (id <= 0) {
            throw new AvaliacaoInvalidaException("ID inválido!");
        }
        this.id = id;
    }

    public static Avaliacao reconstituir(int id, Usuario avaliador, Usuario avaliado, Troca troca,
                                         double nota, String comentario, LocalDateTime dataAvaliacao)
            throws AvaliacaoInvalidaException {
        if (id <= 0) {
            throw new AvaliacaoInvalidaException("ID inválido!");
        }
        Avaliacao a = new Avaliacao(id, avaliador, avaliado, troca, nota, comentario);
        a.dataAvaliacao = dataAvaliacao != null ? dataAvaliacao : LocalDateTime.now();
        return a;
    }

    private void validar(Usuario avaliador, Usuario avaliado, Troca troca, double nota)
            throws AvaliacaoInvalidaException {
        if (troca == null || troca.getStatus() == null || !troca.getStatus().equalsIgnoreCase("CONCLUIDA")) {
            throw new AvaliacaoInvalidaException("Só é possível avaliar uma troca concluída!");
        }
        if (Double.isNaN(nota) || nota < 1.0 || nota > 5.0) {
            throw new AvaliacaoInvalidaException("A nota deve estar entre 1.0 e 5.0.");
        }
        if (avaliador == null || avaliado == null) {
            throw new AvaliacaoInvalidaException("Avaliador ou avaliado inexistente!");
        }
        if (avaliador.getId() == avaliado.getId()) {
            throw new AvaliacaoInvalidaException("Usuário não pode avaliar a si mesmo!");
        }
        Usuario solicitante = troca.getSolicitacao().getSolicitante();
        Usuario destinatario = troca.getSolicitacao().getDestinatario();
        boolean avaliadorParticipou = avaliador.getId() == solicitante.getId() || avaliador.getId() == destinatario.getId();
        boolean avaliadoParticipou = avaliado.getId() == solicitante.getId() || avaliado.getId() == destinatario.getId();
        if (!avaliadorParticipou || !avaliadoParticipou) {
            throw new AvaliacaoInvalidaException("Os usuários precisam ter participado da troca!");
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

    public Usuario getAvaliador() {
        return avaliador;
    }

    public Usuario getAvaliado() {
        return avaliado;
    }

    public Troca getTroca() {
        return troca;
    }

    public double getNota() {
        return nota;
    }

    public String getComentario() {
        return comentario;
    }

    public LocalDateTime getDataAvaliacao() {
        return dataAvaliacao;
    }
}

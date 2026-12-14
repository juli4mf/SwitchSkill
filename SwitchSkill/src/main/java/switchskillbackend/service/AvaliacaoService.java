package switchskillbackend.service;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import switchskillbackend.exception.AvaliacaoInvalidaException;
import switchskillbackend.exception.NotificacaoInvalidaException;
import switchskillbackend.exception.TrocaInvalidaException;
import switchskillbackend.exception.UsuarioInvalidoException;
import switchskillbackend.model.Avaliacao;
import switchskillbackend.model.NotificacaoAvaliacao;
import switchskillbackend.model.Troca;
import switchskillbackend.model.Usuario;
import switchskillbackend.repository.AvaliacaoRepository;
import switchskillbackend.repository.NotificacaoRepository;
import switchskillbackend.repository.TrocaRepository;
import switchskillbackend.repository.UsuarioRepository;

@Service
public class AvaliacaoService {

    private final AvaliacaoRepository avaliacaoRepository;
    private final TrocaRepository trocaRepository;
    private final UsuarioRepository usuarioRepository;
    private final NotificacaoRepository notificacaoRepository;

    public AvaliacaoService(AvaliacaoRepository avaliacaoRepository) {
        this(avaliacaoRepository, null, null, null);
    }

    @Autowired
    public AvaliacaoService(AvaliacaoRepository avaliacaoRepository,
                            TrocaRepository trocaRepository,
                            UsuarioRepository usuarioRepository,
                            NotificacaoRepository notificacaoRepository) {
        if (avaliacaoRepository == null) {
            throw new IllegalArgumentException("Repositório inválido!");
        }
        this.avaliacaoRepository = avaliacaoRepository;
        this.trocaRepository = trocaRepository;
        this.usuarioRepository = usuarioRepository;
        this.notificacaoRepository = notificacaoRepository;
    }

    public void cadastrarAvaliacao(Avaliacao avaliacao) throws AvaliacaoInvalidaException {
        if (avaliacao == null) {
            throw new AvaliacaoInvalidaException("Avaliação vazia!");
        }
        if (!avaliacaoRepository.salvar(avaliacao)) {
            throw new AvaliacaoInvalidaException("Você já avaliou esta troca ou os dados são inválidos.");
        }
        if (notificacaoRepository != null) {
            try {
                String texto = avaliacao.getAvaliador().getNome()
                        + " avaliou você com nota " + avaliacao.getNota() + "!";
                notificacaoRepository.salvar(new NotificacaoAvaliacao(
                        avaliacao.getAvaliado(), avaliacao.getId(), texto));
            } catch (NotificacaoInvalidaException ignored) {
            }
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public Avaliacao avaliarTroca(int trocaId, int avaliadorId, double nota, String comentario)
            throws AvaliacaoInvalidaException, TrocaInvalidaException, UsuarioInvalidoException {
        if (trocaRepository == null || usuarioRepository == null) {
            throw new IllegalStateException("Dependências não configuradas.");
        }
        Troca troca = trocaRepository.buscarTrocaPorId(trocaId);
        if (troca == null) {
            throw new TrocaInvalidaException("Troca não encontrada!");
        }
        Usuario avaliador = usuarioRepository.buscarPorId(avaliadorId);
        if (avaliador == null) {
            throw new UsuarioInvalidoException("Usuário avaliador não encontrado!");
        }

        int solicitanteId = troca.getSolicitacao().getSolicitante().getId();
        int destinatarioId = troca.getSolicitacao().getDestinatario().getId();

        Usuario avaliado;
        if (avaliadorId == solicitanteId) {
            avaliado = troca.getSolicitacao().getDestinatario();
        } else if (avaliadorId == destinatarioId) {
            avaliado = troca.getSolicitacao().getSolicitante();
        } else {
            throw new SecurityException("Você não participou desta troca e não pode avaliá-la.");
        }

        if (avaliacaoRepository.existeAvaliacao(trocaId, avaliadorId)) {
            throw new AvaliacaoInvalidaException("Você já avaliou esta troca!");
        }

        Avaliacao avaliacao = new Avaliacao(avaliador, avaliado, troca, nota, comentario);
        cadastrarAvaliacao(avaliacao);
        return avaliacao;
    }

    public List<Avaliacao> listarAvaliacoesPorUsuario(int idUsuario) {
        if (idUsuario <= 0) {
            return List.of();
        }
        return avaliacaoRepository.listarPorUsuario(idUsuario);
    }

    public boolean jaAvaliouTroca(int trocaId, int avaliadorId) {
        return avaliacaoRepository.existeAvaliacao(trocaId, avaliadorId);
    }

    public double calcularReputacao(int idUsuario) {
        List<Avaliacao> avaliacoes = listarAvaliacoesPorUsuario(idUsuario);
        if (avaliacoes.isEmpty()) {
            return 0.0;
        }
        double soma = 0;
        for (Avaliacao avaliacao : avaliacoes) {
            soma += avaliacao.getNota();
        }
        return Math.round((soma / avaliacoes.size()) * 10.0) / 10.0;
    }
}

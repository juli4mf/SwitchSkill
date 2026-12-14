package switchskillbackend.service;

import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import switchskillbackend.exception.HabilidadeInvalidaException;
import switchskillbackend.exception.NotificacaoInvalidaException;
import switchskillbackend.exception.SolicitacaoInvalidaException;
import switchskillbackend.exception.TrocaInvalidaException;
import switchskillbackend.exception.UsuarioInvalidoException;
import switchskillbackend.model.Habilidade;
import switchskillbackend.model.NotificacaoTroca;
import switchskillbackend.model.SolicitacaoTroca;
import switchskillbackend.model.Troca;
import switchskillbackend.model.Usuario;
import switchskillbackend.repository.HabilidadeRepository;
import switchskillbackend.repository.NotificacaoRepository;
import switchskillbackend.repository.TrocaRepository;
import switchskillbackend.repository.UsuarioRepository;

@Service
public class TrocaService {

    private final TrocaRepository trocaRepository;
    private final UsuarioRepository usuarioRepository;
    private final HabilidadeRepository habilidadeRepository;
    private final NotificacaoRepository notificacaoRepository;

    public TrocaService(TrocaRepository trocaRepository) {
        this(trocaRepository, null, null, null);
    }

    @Autowired
    public TrocaService(TrocaRepository trocaRepository,
                        UsuarioRepository usuarioRepository,
                        HabilidadeRepository habilidadeRepository,
                        NotificacaoRepository notificacaoRepository) {
        if (trocaRepository == null) {
            throw new IllegalArgumentException("Repositório inválido!");
        }
        this.trocaRepository = trocaRepository;
        this.usuarioRepository = usuarioRepository;
        this.habilidadeRepository = habilidadeRepository;
        this.notificacaoRepository = notificacaoRepository;
    }

    public void enviarSolicitacao(SolicitacaoTroca solicitacao) throws SolicitacaoInvalidaException {
        if (solicitacao == null) {
            throw new SolicitacaoInvalidaException("Solicitação vazia!");
        }
        if (!trocaRepository.salvarSolicitacao(solicitacao)) {
            throw new SolicitacaoInvalidaException("Já existe uma solicitação ativa igual ou os dados são inválidos.");
        }
        notificarTroca(solicitacao.getDestinatario(), solicitacao.getId(),
                solicitacao.getSolicitante().getNome() + " enviou uma solicitação de troca: "
                        + solicitacao.getHabilidadeOferecida().getNome() + " por "
                        + solicitacao.getHabilidadeDesejada().getNome() + ".");
    }

    @Transactional(rollbackFor = Exception.class)
    public SolicitacaoTroca criarSolicitacao(int solicitanteId, int destinatarioId,
                                             int habilidadeOferecidaId, int habilidadeDesejadaId)
            throws SolicitacaoInvalidaException, UsuarioInvalidoException, HabilidadeInvalidaException {
        if (usuarioRepository == null || habilidadeRepository == null) {
            throw new IllegalStateException("Repositórios de usuário/habilidade não configurados.");
        }
        Usuario solicitante = usuarioRepository.buscarPorId(solicitanteId);
        Usuario destinatario = usuarioRepository.buscarPorId(destinatarioId);
        if (solicitante == null || destinatario == null) {
            throw new UsuarioInvalidoException("Solicitante ou destinatário não encontrado.");
        }
        Habilidade oferecida = habilidadeRepository.buscarPorId(habilidadeOferecidaId);
        Habilidade desejada = habilidadeRepository.buscarPorId(habilidadeDesejadaId);
        if (oferecida == null || desejada == null) {
            throw new HabilidadeInvalidaException("Habilidade selecionada não encontrada.");
        }

        SolicitacaoTroca solicitacao = new SolicitacaoTroca(solicitante, destinatario, oferecida, desejada);
        enviarSolicitacao(solicitacao);
        return trocaRepository.buscarSolicitacaoPorId(solicitacao.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public SolicitacaoTroca responderSolicitacao(int id, int idUsuario, String resposta)
            throws SolicitacaoInvalidaException, TrocaInvalidaException {
        if (id <= 0 || idUsuario <= 0 || resposta == null || resposta.isBlank()) {
            throw new SolicitacaoInvalidaException("ID inválido ou resposta vazia!");
        }

        SolicitacaoTroca solicitacao = trocaRepository.buscarSolicitacaoPorId(id);
        if (solicitacao == null) {
            throw new SolicitacaoInvalidaException("Solicitação inexistente!");
        }

        if (solicitacao.getDestinatario().getId() != idUsuario) {
            throw new SecurityException("Apenas o destinatário pode responder a esta solicitação.");
        }

        solicitacao.responderSolicitacao(resposta);

        if (!trocaRepository.atualizarSolicitacao(solicitacao)) {
            throw new SolicitacaoInvalidaException("Não foi possível atualizar a solicitação!");
        }

        if ("ACEITA".equalsIgnoreCase(solicitacao.getStatus())) {
            if (trocaRepository.buscarTrocaPorSolicitacaoId(solicitacao.getId()) == null) {
                Troca novaTroca = new Troca(solicitacao);
                if (!trocaRepository.salvarTroca(novaTroca)) {
                    throw new TrocaInvalidaException("Não foi possível iniciar a troca após o aceite.");
                }
            }
            notificarTroca(solicitacao.getSolicitante(), solicitacao.getId(),
                    solicitacao.getDestinatario().getNome() + " aceitou sua solicitação de troca ("
                            + solicitacao.getHabilidadeOferecida().getNome() + " ↔ "
                            + solicitacao.getHabilidadeDesejada().getNome() + ")!");
        } else {
            notificarTroca(solicitacao.getSolicitante(), solicitacao.getId(),
                    solicitacao.getDestinatario().getNome() + " recusou sua solicitação de troca.");
        }

        return trocaRepository.buscarSolicitacaoPorId(id);
    }

    public Troca criarTroca(int idTroca, int idSolicitacao) throws TrocaInvalidaException {
        if (idTroca <= 0 || idSolicitacao <= 0) {
            throw new TrocaInvalidaException("ID(s) inválido(s)!");
        }

        if (trocaRepository.buscarTrocaPorSolicitacaoId(idSolicitacao) != null) {
            throw new TrocaInvalidaException("Essa solicitação já possui uma troca!");
        }

        SolicitacaoTroca solicitacao = trocaRepository.buscarSolicitacaoPorId(idSolicitacao);
        if (solicitacao == null) {
            throw new TrocaInvalidaException("Solicitação inexistente!");
        }

        Troca troca = new Troca(idTroca, solicitacao);
        if (!trocaRepository.salvarTroca(troca)) {
            throw new TrocaInvalidaException("Não foi possível criar a troca!");
        }
        return troca;
    }

    public void atualizarStatusTroca(int id, String novoStatus) throws TrocaInvalidaException {
        atualizarStatusTroca(id, 0, novoStatus, false);
    }

    @Transactional(rollbackFor = Exception.class)
    public Troca atualizarStatusTroca(int id, int usuarioId, String novoStatus) throws TrocaInvalidaException {
        return atualizarStatusTroca(id, usuarioId, novoStatus, true);
    }

    private Troca atualizarStatusTroca(int id, int usuarioId, String novoStatus, boolean validarParticipante)
            throws TrocaInvalidaException {
        if (id <= 0) {
            throw new TrocaInvalidaException("ID inválido!");
        }

        Troca troca = trocaRepository.buscarTrocaPorId(id);
        if (troca == null) {
            throw new TrocaInvalidaException("Troca inexistente!");
        }

        Usuario solicitante = troca.getSolicitacao().getSolicitante();
        Usuario destinatario = troca.getSolicitacao().getDestinatario();

        if (validarParticipante && solicitante.getId() != usuarioId && destinatario.getId() != usuarioId) {
            throw new SecurityException("Você não participa desta troca.");
        }

        troca.setStatus(novoStatus);

        if (!trocaRepository.atualizarTroca(troca)) {
            throw new TrocaInvalidaException("Não foi possível atualizar a troca!");
        }

        if (validarParticipante) {
            Usuario outro = (solicitante.getId() == usuarioId) ? destinatario : solicitante;
            Usuario autor = (solicitante.getId() == usuarioId) ? solicitante : destinatario;
            String acao = "CONCLUIDA".equalsIgnoreCase(troca.getStatus()) ? "concluiu" : "cancelou";
            notificarTroca(outro, troca.getId(),
                    autor.getNome() + " " + acao + " a troca de "
                            + troca.getSolicitacao().getHabilidadeOferecida().getNome() + " por "
                            + troca.getSolicitacao().getHabilidadeDesejada().getNome() + ".");
        }

        return trocaRepository.buscarTrocaPorId(id);
    }

    public List<SolicitacaoTroca> listarSolicitacoesPorUsuario(int usuarioId) {
        return trocaRepository.listarSolicitacoesPorUsuario(usuarioId);
    }

    public List<Troca> listarTrocas() {
        return trocaRepository.listarTrocas();
    }

    public List<Troca> listarHistoricoPorUsuario(int idUsuario) {
        if (idUsuario <= 0) {
            return new ArrayList<>();
        }
        return trocaRepository.listarTrocasPorUsuario(idUsuario);
    }

    public Troca buscarTrocaPorId(int id) throws TrocaInvalidaException {
        Troca troca = trocaRepository.buscarTrocaPorId(id);
        if (troca == null) {
            throw new TrocaInvalidaException("Troca não encontrada!");
        }
        return troca;
    }

    private void notificarTroca(Usuario destino, int referenciaId, String mensagem) {
        if (notificacaoRepository == null || destino == null || destino.getId() <= 0) {
            return;
        }
        try {
            notificacaoRepository.salvar(new NotificacaoTroca(destino, referenciaId, mensagem));
        } catch (NotificacaoInvalidaException ignored) {
        }
    }
}

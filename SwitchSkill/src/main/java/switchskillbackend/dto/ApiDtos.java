package switchskillbackend.dto;

import java.time.LocalDateTime;
import java.util.List;
import switchskillbackend.model.Avaliacao;
import switchskillbackend.model.Habilidade;
import switchskillbackend.model.Mensagem;
import switchskillbackend.model.Notificacao;
import switchskillbackend.model.SolicitacaoTroca;
import switchskillbackend.model.Troca;
import switchskillbackend.model.Usuario;

public final class ApiDtos {

    private ApiDtos() {
    }

    public record RegisterRequest(String nome, String email, String senha, String descricao) {}
    public record LoginRequest(String email, String senha) {}
    public record UpdateProfileRequest(String nome, String descricao) {}
    public record ChangePasswordRequest(String senhaAtual, String novaSenha) {}
    public record UserSkillRequest(Integer habilidadeId, String tipo) {}
    public record CreateSkillRequest(String nome, String categoria, String nivel) {}
    public record CreateSolicitacaoRequest(Integer destinatarioId, Integer habilidadeOferecidaId, Integer habilidadeDesejadaId) {}
    public record ResponderSolicitacaoRequest(String resposta) {}
    public record UpdateTrocaStatusRequest(String status) {}
    public record SendMessageRequest(Integer destinatarioId, String conteudo) {}
    public record CreateAvaliacaoRequest(Integer trocaId, Double nota, String comentario) {}

    public record HabilidadeDto(
            int id, String nome, String categoria, String nivel,
            Integer totalOferecem, Integer totalDesejam
    ) {
        public static HabilidadeDto from(Habilidade h) {
            return new HabilidadeDto(h.getId(), h.getNome(), h.getCategoria(), h.getNivel(), null, null);
        }

        public static HabilidadeDto fromWithStats(Habilidade h, int oferecem, int desejam) {
            return new HabilidadeDto(h.getId(), h.getNome(), h.getCategoria(), h.getNivel(), oferecem, desejam);
        }
    }

    public record UsuarioResumoDto(
            int id, String nome, String email, String descricao, LocalDateTime dataCadastro,
            List<HabilidadeDto> habilidadesOferecidas, List<HabilidadeDto> habilidadesDesejadas,
            double reputacaoMedia, int totalAvaliacoes, boolean compativel
    ) {
        public static UsuarioResumoDto from(Usuario u, boolean incluirEmail, double reputacao, int totalAval, boolean compativel) {
            return new UsuarioResumoDto(
                    u.getId(), u.getNome(), incluirEmail ? u.getEmail() : null, u.getDescricao(), u.getDataCadastro(),
                    u.getHabilidadesOferecidas().stream().map(HabilidadeDto::from).toList(),
                    u.getHabilidadesDesejadas().stream().map(HabilidadeDto::from).toList(),
                    reputacao, totalAval, compativel
            );
        }
    }

    public record AuthResponse(String token, UsuarioResumoDto usuario) {}

    public record RecomendacaoDto(
            UsuarioResumoDto parceiro, List<HabilidadeDto> voceEnsina,
            List<HabilidadeDto> voceAprende, int pontuacao
    ) {}

    public record SolicitacaoDto(
            int id, int solicitanteId, String solicitanteNome,
            int destinatarioId, String destinatarioNome,
            HabilidadeDto habilidadeOferecida, HabilidadeDto habilidadeDesejada,
            String status, LocalDateTime dataSolicitacao
    ) {
        public static SolicitacaoDto from(SolicitacaoTroca s) {
            return new SolicitacaoDto(
                    s.getId(), s.getSolicitante().getId(), s.getSolicitante().getNome(),
                    s.getDestinatario().getId(), s.getDestinatario().getNome(),
                    HabilidadeDto.from(s.getHabilidadeOferecida()),
                    HabilidadeDto.from(s.getHabilidadeDesejada()),
                    s.getStatus(), s.getDataSolicitacao()
            );
        }
    }

    public record TrocaDto(
            int id, int solicitacaoId, int solicitanteId, String solicitanteNome,
            int destinatarioId, String destinatarioNome,
            HabilidadeDto habilidadeSolicitante, HabilidadeDto habilidadeDestinatario,
            String status, LocalDateTime dataInicio, LocalDateTime dataConclusao,
            boolean jaAvaliadaPeloUsuario
    ) {
        public static TrocaDto from(Troca t, boolean jaAvaliada) {
            SolicitacaoTroca st = t.getSolicitacao();
            return new TrocaDto(
                    t.getId(), st.getId(), st.getSolicitante().getId(), st.getSolicitante().getNome(),
                    st.getDestinatario().getId(), st.getDestinatario().getNome(),
                    HabilidadeDto.from(st.getHabilidadeOferecida()),
                    HabilidadeDto.from(st.getHabilidadeDesejada()),
                    t.getStatus(), t.getDataInicio(), t.getDataConclusao(), jaAvaliada
            );
        }
    }

    public record AvaliacaoDto(
            int id, int trocaId, int avaliadorId, String avaliadorNome,
            int avaliadoId, String avaliadoNome, double nota, String comentario, LocalDateTime dataAvaliacao
    ) {
        public static AvaliacaoDto from(Avaliacao a) {
            return new AvaliacaoDto(
                    a.getId(), a.getTroca().getId(), a.getAvaliador().getId(), a.getAvaliador().getNome(),
                    a.getAvaliado().getId(), a.getAvaliado().getNome(), a.getNota(), a.getComentario(), a.getDataAvaliacao()
            );
        }
    }

    public record MensagemDto(
            int id, int remetenteId, String remetenteNome, int destinatarioId, String destinatarioNome,
            String conteudo, LocalDateTime dataEnvio, boolean lida
    ) {
        public static MensagemDto from(Mensagem m) {
            return new MensagemDto(
                    m.getId(), m.getRemetente().getId(), m.getRemetente().getNome(),
                    m.getDestinatario().getId(), m.getDestinatario().getNome(),
                    m.getConteudo(), m.getDataEnvio(), m.isLida()
            );
        }
    }

    public record ConversaResumoDto(
            int parceiroId, String parceiroNome, String parceiroDescricao,
            String ultimaMensagem, LocalDateTime ultimaDataEnvio, long naoLidas
    ) {}

    public record NotificacaoDto(
            int id, String tipo, String mensagem, boolean lida,
            LocalDateTime dataEnvio, Integer referenciaId
    ) {
        public static NotificacaoDto from(Notificacao n) {
            return new NotificacaoDto(
                    n.getId(), n.getTipo(), n.obterTextoExibicao(),
                    n.isLida(), n.getDataEnvio(), n.getReferenciaId()
            );
        }
    }
}

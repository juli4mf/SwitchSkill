package switchskillbackend.repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.List;
import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import switchskillbackend.exception.AvaliacaoInvalidaException;
import switchskillbackend.exception.HabilidadeInvalidaException;
import switchskillbackend.exception.SolicitacaoInvalidaException;
import switchskillbackend.exception.TrocaInvalidaException;
import switchskillbackend.exception.UsuarioInvalidoException;
import switchskillbackend.model.Avaliacao;
import switchskillbackend.model.Habilidade;
import switchskillbackend.model.SolicitacaoTroca;
import switchskillbackend.model.Troca;
import switchskillbackend.model.Usuario;

@Repository
public class AvaliacaoRepository {

    private static final String SQL_BASE =
            "SELECT a.id AS a_id, a.nota AS a_nota, a.comentario AS a_com, a.data_avaliacao AS a_data, "
            + "av.id AS av_id, av.nome AS av_nome, av.email AS av_email, av.senha AS av_senha, av.descricao AS av_desc, av.data_cadastro AS av_data, "
            + "ao.id AS ao_id, ao.nome AS ao_nome, ao.email AS ao_email, ao.senha AS ao_senha, ao.descricao AS ao_desc, ao.data_cadastro AS ao_data, "
            + "t.id AS t_id, t.status AS t_status, t.data_inicio AS t_inicio, t.data_conclusao AS t_conclusao, "
            + "st.id AS st_id, st.status AS st_status, st.data_solicitacao AS st_data, "
            + "us.id AS us_id, us.nome AS us_nome, us.email AS us_email, us.senha AS us_senha, us.descricao AS us_desc, us.data_cadastro AS us_data, "
            + "ud.id AS ud_id, ud.nome AS ud_nome, ud.email AS ud_email, ud.senha AS ud_senha, ud.descricao AS ud_desc, ud.data_cadastro AS ud_data, "
            + "ho.id AS ho_id, ho.nome AS ho_nome, ho.categoria AS ho_cat, ho.nivel AS ho_niv, "
            + "hd.id AS hd_id, hd.nome AS hd_nome, hd.categoria AS hd_cat, hd.nivel AS hd_niv "
            + "FROM avaliacao a "
            + "INNER JOIN usuario av ON av.id = a.avaliador_id "
            + "INNER JOIN usuario ao ON ao.id = a.avaliado_id "
            + "INNER JOIN troca t ON t.id = a.troca_id "
            + "INNER JOIN solicitacao_troca st ON st.id = t.solicitacao_id "
            + "INNER JOIN usuario us ON us.id = st.solicitante_id "
            + "INNER JOIN usuario ud ON ud.id = st.destinatario_id "
            + "INNER JOIN habilidade ho ON ho.id = st.habilidade_oferecida_id "
            + "INNER JOIN habilidade hd ON hd.id = st.habilidade_desejada_id ";

    private final JdbcTemplate jdbc;

    public AvaliacaoRepository() {
        this.jdbc = JdbcSupport.criarJdbcTemplate(null);
    }

    @Autowired
    public AvaliacaoRepository(DataSource dataSource) {
        this.jdbc = JdbcSupport.criarJdbcTemplate(dataSource);
    }

    public boolean salvar(Avaliacao avaliacao) {
        if (avaliacao == null || avaliacao.getAvaliador() == null
                || avaliacao.getAvaliado() == null || avaliacao.getTroca() == null) {
            return false;
        }
        if (avaliacao.getAvaliador().getId() == avaliacao.getAvaliado().getId()) {
            return false;
        }

        if (existeAvaliacao(avaliacao.getTroca().getId(), avaliacao.getAvaliador().getId())) {
            return false;
        }

        String sql = "INSERT INTO avaliacao (troca_id, avaliador_id, avaliado_id, nota, comentario) VALUES (?, ?, ?, ?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();

        int rows = jdbc.update(conn -> {
            PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setInt(1, avaliacao.getTroca().getId());
            ps.setInt(2, avaliacao.getAvaliador().getId());
            ps.setInt(3, avaliacao.getAvaliado().getId());
            ps.setDouble(4, avaliacao.getNota());
            ps.setString(5, avaliacao.getComentario());
            return ps;
        }, keyHolder);

        if (rows > 0 && keyHolder.getKey() != null) {
            avaliacao.definirId(keyHolder.getKey().intValue());
            return true;
        }
        return false;
    }

    public boolean existeAvaliacao(int trocaId, int avaliadorId) {
        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM avaliacao WHERE troca_id = ? AND avaliador_id = ?",
                Integer.class,
                trocaId, avaliadorId
        );
        return count != null && count > 0;
    }

    public List<Avaliacao> listarPorUsuario(int idUsuario) {
        if (idUsuario <= 0) {
            return List.of();
        }
        return jdbc.query(
                SQL_BASE + "WHERE a.avaliado_id = ? ORDER BY a.data_avaliacao DESC, a.id DESC",
                (rs, rowNum) -> mapearAvaliacao(rs),
                idUsuario
        );
    }

    public List<Avaliacao> listarPorTroca(int trocaId) {
        if (trocaId <= 0) {
            return List.of();
        }
        return jdbc.query(
                SQL_BASE + "WHERE a.troca_id = ? ORDER BY a.data_avaliacao DESC",
                (rs, rowNum) -> mapearAvaliacao(rs),
                trocaId
        );
    }

    public List<Avaliacao> listarTodas() {
        return jdbc.query(
                SQL_BASE + "ORDER BY a.data_avaliacao DESC, a.id DESC",
                (rs, rowNum) -> mapearAvaliacao(rs)
        );
    }

    private Avaliacao mapearAvaliacao(java.sql.ResultSet rs) throws java.sql.SQLException {
        try {
            Usuario avaliador = new Usuario(
                    rs.getInt("av_id"), rs.getString("av_nome"), rs.getString("av_email"),
                    rs.getString("av_senha"), rs.getString("av_desc"),
                    rs.getTimestamp("av_data") != null ? rs.getTimestamp("av_data").toLocalDateTime() : null
            );
            Usuario avaliado = new Usuario(
                    rs.getInt("ao_id"), rs.getString("ao_nome"), rs.getString("ao_email"),
                    rs.getString("ao_senha"), rs.getString("ao_desc"),
                    rs.getTimestamp("ao_data") != null ? rs.getTimestamp("ao_data").toLocalDateTime() : null
            );
            Usuario solicitante = new Usuario(
                    rs.getInt("us_id"), rs.getString("us_nome"), rs.getString("us_email"),
                    rs.getString("us_senha"), rs.getString("us_desc"),
                    rs.getTimestamp("us_data") != null ? rs.getTimestamp("us_data").toLocalDateTime() : null
            );
            Usuario destinatario = new Usuario(
                    rs.getInt("ud_id"), rs.getString("ud_nome"), rs.getString("ud_email"),
                    rs.getString("ud_senha"), rs.getString("ud_desc"),
                    rs.getTimestamp("ud_data") != null ? rs.getTimestamp("ud_data").toLocalDateTime() : null
            );
            Habilidade oferecida = new Habilidade(
                    rs.getInt("ho_id"), rs.getString("ho_nome"), rs.getString("ho_cat"), rs.getString("ho_niv")
            );
            Habilidade desejada = new Habilidade(
                    rs.getInt("hd_id"), rs.getString("hd_nome"), rs.getString("hd_cat"), rs.getString("hd_niv")
            );
            SolicitacaoTroca solicitacao = SolicitacaoTroca.reconstituir(
                    rs.getInt("st_id"), solicitante, destinatario, oferecida, desejada,
                    rs.getString("st_status"),
                    rs.getTimestamp("st_data") != null ? rs.getTimestamp("st_data").toLocalDateTime() : null
            );
            Troca troca = Troca.reconstituir(
                    rs.getInt("t_id"), solicitacao, rs.getString("t_status"),
                    rs.getTimestamp("t_inicio") != null ? rs.getTimestamp("t_inicio").toLocalDateTime() : null,
                    rs.getTimestamp("t_conclusao") != null ? rs.getTimestamp("t_conclusao").toLocalDateTime() : null
            );
            Timestamp ts = rs.getTimestamp("a_data");
            return Avaliacao.reconstituir(
                    rs.getInt("a_id"),
                    avaliador,
                    avaliado,
                    troca,
                    rs.getDouble("a_nota"),
                    rs.getString("a_com"),
                    ts != null ? ts.toLocalDateTime() : null
            );
        } catch (UsuarioInvalidoException | HabilidadeInvalidaException
                 | SolicitacaoInvalidaException | TrocaInvalidaException | AvaliacaoInvalidaException e) {
            throw new IllegalStateException("Erro ao mapear avaliação do banco: " + e.getMessage(), e);
        }
    }
}

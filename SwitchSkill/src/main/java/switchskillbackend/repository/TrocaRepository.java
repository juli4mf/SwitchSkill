package switchskillbackend.repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import switchskillbackend.exception.HabilidadeInvalidaException;
import switchskillbackend.exception.SolicitacaoInvalidaException;
import switchskillbackend.exception.TrocaInvalidaException;
import switchskillbackend.exception.UsuarioInvalidoException;
import switchskillbackend.model.Habilidade;
import switchskillbackend.model.SolicitacaoTroca;
import switchskillbackend.model.Troca;
import switchskillbackend.model.Usuario;

@Repository
public class TrocaRepository {

    private static final String SQL_SOLICITACAO_BASE =
            "SELECT st.id AS st_id, st.status AS st_status, st.data_solicitacao AS st_data, "
            + "us.id AS us_id, us.nome AS us_nome, us.email AS us_email, us.senha AS us_senha, us.descricao AS us_desc, us.data_cadastro AS us_data, "
            + "ud.id AS ud_id, ud.nome AS ud_nome, ud.email AS ud_email, ud.senha AS ud_senha, ud.descricao AS ud_desc, ud.data_cadastro AS ud_data, "
            + "ho.id AS ho_id, ho.nome AS ho_nome, ho.categoria AS ho_cat, ho.nivel AS ho_niv, "
            + "hd.id AS hd_id, hd.nome AS hd_nome, hd.categoria AS hd_cat, hd.nivel AS hd_niv "
            + "FROM solicitacao_troca st "
            + "INNER JOIN usuario us ON us.id = st.solicitante_id "
            + "INNER JOIN usuario ud ON ud.id = st.destinatario_id "
            + "INNER JOIN habilidade ho ON ho.id = st.habilidade_oferecida_id "
            + "INNER JOIN habilidade hd ON hd.id = st.habilidade_desejada_id ";

    private static final String SQL_TROCA_BASE =
            "SELECT t.id AS t_id, t.status AS t_status, t.data_inicio AS t_inicio, t.data_conclusao AS t_conclusao, "
            + "st.id AS st_id, st.status AS st_status, st.data_solicitacao AS st_data, "
            + "us.id AS us_id, us.nome AS us_nome, us.email AS us_email, us.senha AS us_senha, us.descricao AS us_desc, us.data_cadastro AS us_data, "
            + "ud.id AS ud_id, ud.nome AS ud_nome, ud.email AS ud_email, ud.senha AS ud_senha, ud.descricao AS ud_desc, ud.data_cadastro AS ud_data, "
            + "ho.id AS ho_id, ho.nome AS ho_nome, ho.categoria AS ho_cat, ho.nivel AS ho_niv, "
            + "hd.id AS hd_id, hd.nome AS hd_nome, hd.categoria AS hd_cat, hd.nivel AS hd_niv "
            + "FROM troca t "
            + "INNER JOIN solicitacao_troca st ON st.id = t.solicitacao_id "
            + "INNER JOIN usuario us ON us.id = st.solicitante_id "
            + "INNER JOIN usuario ud ON ud.id = st.destinatario_id "
            + "INNER JOIN habilidade ho ON ho.id = st.habilidade_oferecida_id "
            + "INNER JOIN habilidade hd ON hd.id = st.habilidade_desejada_id ";

    private final JdbcTemplate jdbc;

    public TrocaRepository() {
        this.jdbc = JdbcSupport.criarJdbcTemplate(null);
    }

    @Autowired
    public TrocaRepository(DataSource dataSource) {
        this.jdbc = JdbcSupport.criarJdbcTemplate(dataSource);
    }

    public SolicitacaoTroca buscarSolicitacaoPorId(int id) {
        if (id <= 0) {
            return null;
        }
        List<SolicitacaoTroca> lista = jdbc.query(
                SQL_SOLICITACAO_BASE + "WHERE st.id = ?",
                (rs, rowNum) -> mapearSolicitacao(rs),
                id
        );
        return lista.isEmpty() ? null : lista.get(0);
    }

    public Troca buscarTrocaPorId(int id) {
        if (id <= 0) {
            return null;
        }
        List<Troca> lista = jdbc.query(
                SQL_TROCA_BASE + "WHERE t.id = ?",
                (rs, rowNum) -> mapearTroca(rs),
                id
        );
        return lista.isEmpty() ? null : lista.get(0);
    }

    public Troca buscarTrocaPorSolicitacaoId(int solicitacaoId) {
        if (solicitacaoId <= 0) {
            return null;
        }
        List<Troca> lista = jdbc.query(
                SQL_TROCA_BASE + "WHERE t.solicitacao_id = ?",
                (rs, rowNum) -> mapearTroca(rs),
                solicitacaoId
        );
        return lista.isEmpty() ? null : lista.get(0);
    }

    public boolean salvarSolicitacao(SolicitacaoTroca solicitacao) {
        if (solicitacao == null) {
            return false;
        }
        if (solicitacao.getId() > 0 && buscarSolicitacaoPorId(solicitacao.getId()) != null) {
            return false;
        }

        Integer ativa = jdbc.queryForObject(
                "SELECT COUNT(*) FROM solicitacao_troca "
                + "WHERE solicitante_id = ? AND destinatario_id = ? "
                + "AND habilidade_oferecida_id = ? AND habilidade_desejada_id = ? "
                + "AND status <> 'RECUSADA'",
                Integer.class,
                solicitacao.getSolicitante().getId(),
                solicitacao.getDestinatario().getId(),
                solicitacao.getHabilidadeOferecida().getId(),
                solicitacao.getHabilidadeDesejada().getId()
        );
        if (ativa != null && ativa > 0) {
            return false;
        }

        String sql = "INSERT INTO solicitacao_troca "
                + "(solicitante_id, destinatario_id, habilidade_oferecida_id, habilidade_desejada_id, status) "
                + "VALUES (?, ?, ?, ?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();

        int rows = jdbc.update(conn -> {
            PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setInt(1, solicitacao.getSolicitante().getId());
            ps.setInt(2, solicitacao.getDestinatario().getId());
            ps.setInt(3, solicitacao.getHabilidadeOferecida().getId());
            ps.setInt(4, solicitacao.getHabilidadeDesejada().getId());
            ps.setString(5, solicitacao.getStatus());
            return ps;
        }, keyHolder);

        if (rows > 0 && keyHolder.getKey() != null) {
            solicitacao.definirId(keyHolder.getKey().intValue());
            return true;
        }
        return false;
    }

    public boolean salvarTroca(Troca troca) {
        if (troca == null || troca.getSolicitacao() == null) {
            return false;
        }
        if (troca.getId() > 0 && buscarTrocaPorId(troca.getId()) != null) {
            return false;
        }
        if (buscarTrocaPorSolicitacaoId(troca.getSolicitacao().getId()) != null) {
            return false;
        }

        String sql = "INSERT INTO troca (solicitacao_id, status) VALUES (?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();

        int rows = jdbc.update(conn -> {
            PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setInt(1, troca.getSolicitacao().getId());
            ps.setString(2, troca.getStatus());
            return ps;
        }, keyHolder);

        if (rows > 0 && keyHolder.getKey() != null) {
            troca.definirId(keyHolder.getKey().intValue());
            return true;
        }
        return false;
    }

    public List<SolicitacaoTroca> listarSolicitacoes() {
        return jdbc.query(
                SQL_SOLICITACAO_BASE + "ORDER BY st.data_solicitacao DESC, st.id DESC",
                (rs, rowNum) -> mapearSolicitacao(rs)
        );
    }

    public List<SolicitacaoTroca> listarSolicitacoesPorUsuario(int idUsuario) {
        if (idUsuario <= 0) {
            return List.of();
        }
        return jdbc.query(
                SQL_SOLICITACAO_BASE + "WHERE st.solicitante_id = ? OR st.destinatario_id = ? ORDER BY st.data_solicitacao DESC, st.id DESC",
                (rs, rowNum) -> mapearSolicitacao(rs),
                idUsuario, idUsuario
        );
    }

    public List<Troca> listarTrocas() {
        return jdbc.query(
                SQL_TROCA_BASE + "ORDER BY t.data_inicio DESC, t.id DESC",
                (rs, rowNum) -> mapearTroca(rs)
        );
    }

    public List<Troca> listarTrocasPorUsuario(int idUsuario) {
        if (idUsuario <= 0) {
            return List.of();
        }
        return jdbc.query(
                SQL_TROCA_BASE + "WHERE st.solicitante_id = ? OR st.destinatario_id = ? ORDER BY t.data_inicio DESC, t.id DESC",
                (rs, rowNum) -> mapearTroca(rs),
                idUsuario, idUsuario
        );
    }

    public boolean removerSolicitacaoPorId(int id) {
        if (id <= 0) {
            return false;
        }
        return jdbc.update("DELETE FROM solicitacao_troca WHERE id = ?", id) > 0;
    }

    public boolean removerTrocaPorId(int id) {
        if (id <= 0) {
            return false;
        }
        return jdbc.update("DELETE FROM troca WHERE id = ?", id) > 0;
    }

    public boolean atualizarSolicitacao(SolicitacaoTroca solicitacao) {
        if (solicitacao == null || solicitacao.getId() <= 0) {
            return false;
        }
        int rows = jdbc.update(
                "UPDATE solicitacao_troca SET status = ? WHERE id = ?",
                solicitacao.getStatus(),
                solicitacao.getId()
        );
        return rows > 0;
    }

    public boolean atualizarTroca(Troca troca) {
        if (troca == null || troca.getId() <= 0) {
            return false;
        }
        Timestamp conclusao = troca.getDataConclusao() != null
                ? Timestamp.valueOf(troca.getDataConclusao())
                : ("CONCLUIDA".equalsIgnoreCase(troca.getStatus()) || "CANCELADA".equalsIgnoreCase(troca.getStatus())
                    ? Timestamp.valueOf(LocalDateTime.now()) : null);

        int rows = jdbc.update(
                "UPDATE troca SET status = ?, data_conclusao = ? WHERE id = ?",
                troca.getStatus(),
                conclusao,
                troca.getId()
        );
        return rows > 0;
    }

    private SolicitacaoTroca mapearSolicitacao(java.sql.ResultSet rs) throws java.sql.SQLException {
        try {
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
            Timestamp ts = rs.getTimestamp("st_data");
            return SolicitacaoTroca.reconstituir(
                    rs.getInt("st_id"),
                    solicitante,
                    destinatario,
                    oferecida,
                    desejada,
                    rs.getString("st_status"),
                    ts != null ? ts.toLocalDateTime() : null
            );
        } catch (UsuarioInvalidoException | HabilidadeInvalidaException | SolicitacaoInvalidaException e) {
            throw new IllegalStateException("Erro ao mapear solicitação do banco: " + e.getMessage(), e);
        }
    }

    private Troca mapearTroca(java.sql.ResultSet rs) throws java.sql.SQLException {
        try {
            SolicitacaoTroca solicitacao = mapearSolicitacao(rs);
            Timestamp tsInicio = rs.getTimestamp("t_inicio");
            Timestamp tsConclusao = rs.getTimestamp("t_conclusao");
            return Troca.reconstituir(
                    rs.getInt("t_id"),
                    solicitacao,
                    rs.getString("t_status"),
                    tsInicio != null ? tsInicio.toLocalDateTime() : null,
                    tsConclusao != null ? tsConclusao.toLocalDateTime() : null
            );
        } catch (TrocaInvalidaException e) {
            throw new IllegalStateException("Erro ao mapear troca do banco: " + e.getMessage(), e);
        }
    }
}

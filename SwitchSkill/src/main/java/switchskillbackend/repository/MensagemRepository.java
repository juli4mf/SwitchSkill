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
import switchskillbackend.exception.MensagemInvalidaException;
import switchskillbackend.exception.UsuarioInvalidoException;
import switchskillbackend.model.Mensagem;
import switchskillbackend.model.Usuario;

@Repository
public class MensagemRepository {

    private static final String SQL_BASE =
            "SELECT m.id AS m_id, m.conteudo AS m_cont, m.data_envio AS m_data, m.lida AS m_lida, "
            + "ur.id AS ur_id, ur.nome AS ur_nome, ur.email AS ur_email, ur.senha AS ur_senha, ur.descricao AS ur_desc, ur.data_cadastro AS ur_data, "
            + "ud.id AS ud_id, ud.nome AS ud_nome, ud.email AS ud_email, ud.senha AS ud_senha, ud.descricao AS ud_desc, ud.data_cadastro AS ud_data "
            + "FROM mensagem m "
            + "INNER JOIN usuario ur ON ur.id = m.remetente_id "
            + "INNER JOIN usuario ud ON ud.id = m.destinatario_id ";

    private final JdbcTemplate jdbc;

    public MensagemRepository() {
        this.jdbc = JdbcSupport.criarJdbcTemplate(null);
    }

    @Autowired
    public MensagemRepository(DataSource dataSource) {
        this.jdbc = JdbcSupport.criarJdbcTemplate(dataSource);
    }

    public boolean salvar(Mensagem mensagem) {
        if (mensagem == null || mensagem.getRemetente() == null || mensagem.getDestinatario() == null
                || mensagem.getConteudo() == null || mensagem.getConteudo().isBlank()) {
            return false;
        }
        if (mensagem.getRemetente().getId() == mensagem.getDestinatario().getId()) {
            return false;
        }

        String sql = "INSERT INTO mensagem (remetente_id, destinatario_id, conteudo, lida) VALUES (?, ?, ?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();

        int rows = jdbc.update(conn -> {
            PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setInt(1, mensagem.getRemetente().getId());
            ps.setInt(2, mensagem.getDestinatario().getId());
            ps.setString(3, mensagem.getConteudo());
            ps.setBoolean(4, mensagem.isLida());
            return ps;
        }, keyHolder);

        if (rows > 0 && keyHolder.getKey() != null) {
            mensagem.definirId(keyHolder.getKey().intValue());
            return true;
        }
        return false;
    }

    public List<Mensagem> listarConversa(int idUsuario1, int idUsuario2) {
        if (idUsuario1 <= 0 || idUsuario2 <= 0) {
            return List.of();
        }
        return jdbc.query(
                SQL_BASE + "WHERE (m.remetente_id = ? AND m.destinatario_id = ?) "
                + "OR (m.remetente_id = ? AND m.destinatario_id = ?) "
                + "ORDER BY m.data_envio ASC, m.id ASC",
                (rs, rowNum) -> mapearMensagem(rs),
                idUsuario1, idUsuario2, idUsuario2, idUsuario1
        );
    }

    public List<Mensagem> listarTodas() {
        return jdbc.query(
                SQL_BASE + "ORDER BY m.data_envio DESC, m.id DESC",
                (rs, rowNum) -> mapearMensagem(rs)
        );
    }

    public List<Mensagem> listarNaoLidasPorUsuario(int idUsuario) {
        if (idUsuario <= 0) {
            return List.of();
        }
        return jdbc.query(
                SQL_BASE + "WHERE m.destinatario_id = ? AND m.lida = FALSE ORDER BY m.data_envio DESC, m.id DESC",
                (rs, rowNum) -> mapearMensagem(rs),
                idUsuario
        );
    }

    public boolean marcarComoLida(int idMensagem) {
        if (idMensagem <= 0) {
            return false;
        }
        return jdbc.update("UPDATE mensagem SET lida = TRUE WHERE id = ?", idMensagem) > 0;
    }

    public int marcarConversaComoLida(int destinatarioId, int remetenteId) {
        if (destinatarioId <= 0 || remetenteId <= 0) {
            return 0;
        }
        return jdbc.update(
                "UPDATE mensagem SET lida = TRUE WHERE destinatario_id = ? AND remetente_id = ? AND lida = FALSE",
                destinatarioId, remetenteId
        );
    }

    public List<Integer> listarIdsParceirosDeConversa(int usuarioId) {
        if (usuarioId <= 0) {
            return List.of();
        }
        String sql = "SELECT DISTINCT parceiro_id FROM ("
                + "  SELECT CASE WHEN st.solicitante_id = ? THEN st.destinatario_id ELSE st.solicitante_id END AS parceiro_id "
                + "  FROM solicitacao_troca st WHERE (st.solicitante_id = ? OR st.destinatario_id = ?) AND st.status <> 'RECUSADA' "
                + "  UNION "
                + "  SELECT CASE WHEN m.remetente_id = ? THEN m.destinatario_id ELSE m.remetente_id END AS parceiro_id "
                + "  FROM mensagem m WHERE m.remetente_id = ? OR m.destinatario_id = ?"
                + ") AS parceiros";
        return jdbc.queryForList(sql, Integer.class, usuarioId, usuarioId, usuarioId, usuarioId, usuarioId, usuarioId);
    }

    private Mensagem mapearMensagem(java.sql.ResultSet rs) throws java.sql.SQLException {
        try {
            Usuario remetente = new Usuario(
                    rs.getInt("ur_id"), rs.getString("ur_nome"), rs.getString("ur_email"),
                    rs.getString("ur_senha"), rs.getString("ur_desc"),
                    rs.getTimestamp("ur_data") != null ? rs.getTimestamp("ur_data").toLocalDateTime() : null
            );
            Usuario destinatario = new Usuario(
                    rs.getInt("ud_id"), rs.getString("ud_nome"), rs.getString("ud_email"),
                    rs.getString("ud_senha"), rs.getString("ud_desc"),
                    rs.getTimestamp("ud_data") != null ? rs.getTimestamp("ud_data").toLocalDateTime() : null
            );
            Timestamp ts = rs.getTimestamp("m_data");
            return Mensagem.reconstituir(
                    rs.getInt("m_id"),
                    remetente,
                    destinatario,
                    rs.getString("m_cont"),
                    ts != null ? ts.toLocalDateTime() : null,
                    rs.getBoolean("m_lida")
            );
        } catch (UsuarioInvalidoException | MensagemInvalidaException e) {
            throw new IllegalStateException("Erro ao mapear mensagem do banco: " + e.getMessage(), e);
        }
    }
}

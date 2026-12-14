package switchskillbackend.repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.List;
import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import switchskillbackend.exception.NotificacaoInvalidaException;
import switchskillbackend.exception.UsuarioInvalidoException;
import switchskillbackend.model.Notificacao;
import switchskillbackend.model.NotificacaoAvaliacao;
import switchskillbackend.model.NotificacaoMensagem;
import switchskillbackend.model.NotificacaoTroca;
import switchskillbackend.model.Usuario;

@Repository
public class NotificacaoRepository {

    private static final String SQL_BASE =
            "SELECT n.id AS n_id, n.tipo AS n_tipo, n.mensagem AS n_msg, n.lida AS n_lida, "
            + "n.data_envio AS n_data, n.referencia_id AS n_ref, "
            + "u.id AS u_id, u.nome AS u_nome, u.email AS u_email, u.senha AS u_senha, u.descricao AS u_desc, u.data_cadastro AS u_data "
            + "FROM notificacao n "
            + "INNER JOIN usuario u ON u.id = n.destinatario_id ";

    private final JdbcTemplate jdbc;

    public NotificacaoRepository() {
        this.jdbc = JdbcSupport.criarJdbcTemplate(null);
    }

    @Autowired
    public NotificacaoRepository(DataSource dataSource) {
        this.jdbc = JdbcSupport.criarJdbcTemplate(dataSource);
    }

    public boolean salvar(Notificacao notificacao) {
        if (notificacao == null || notificacao.getDestinatario() == null
                || notificacao.getDestinatario().getId() <= 0) {
            return false;
        }

        String sql = "INSERT INTO notificacao (destinatario_id, tipo, mensagem, lida, referencia_id) VALUES (?, ?, ?, ?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();

        int rows = jdbc.update(conn -> {
            PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setInt(1, notificacao.getDestinatario().getId());
            ps.setString(2, notificacao.getTipo());
            String texto = notificacao.obterTextoExibicao();
            if (texto.length() > 255) {
                texto = texto.substring(0, 255);
            }
            ps.setString(3, texto);
            ps.setBoolean(4, notificacao.isLida());
            if (notificacao.getReferenciaId() != null) {
                ps.setInt(5, notificacao.getReferenciaId());
            } else {
                ps.setNull(5, Types.INTEGER);
            }
            return ps;
        }, keyHolder);

        if (rows > 0 && keyHolder.getKey() != null) {
            notificacao.definirId(keyHolder.getKey().intValue());
            return true;
        }
        return false;
    }

    public Notificacao buscarPorId(int id) {
        if (id <= 0) {
            return null;
        }
        List<Notificacao> lista = jdbc.query(
                SQL_BASE + "WHERE n.id = ?",
                (rs, rowNum) -> mapearNotificacao(rs),
                id
        );
        return lista.isEmpty() ? null : lista.get(0);
    }

    public List<Notificacao> listarPorUsuario(int idUsuario) {
        if (idUsuario <= 0) {
            return List.of();
        }
        return jdbc.query(
                SQL_BASE + "WHERE n.destinatario_id = ? ORDER BY n.lida ASC, n.data_envio DESC, n.id DESC",
                (rs, rowNum) -> mapearNotificacao(rs),
                idUsuario
        );
    }

    public List<Notificacao> listarTodas() {
        return jdbc.query(
                SQL_BASE + "ORDER BY n.data_envio DESC, n.id DESC",
                (rs, rowNum) -> mapearNotificacao(rs)
        );
    }

    public boolean marcarComoLida(int idNotificacao) {
        if (idNotificacao <= 0) {
            return false;
        }
        return jdbc.update("UPDATE notificacao SET lida = TRUE WHERE id = ?", idNotificacao) > 0;
    }

    public int marcarTodasComoLidas(int idUsuario) {
        if (idUsuario <= 0) {
            return 0;
        }
        return jdbc.update("UPDATE notificacao SET lida = TRUE WHERE destinatario_id = ? AND lida = FALSE", idUsuario);
    }

    public List<Notificacao> listarNaoLidasPorUsuario(int idUsuario) {
        if (idUsuario <= 0) {
            return List.of();
        }
        return jdbc.query(
                SQL_BASE + "WHERE n.destinatario_id = ? AND n.lida = FALSE ORDER BY n.data_envio DESC, n.id DESC",
                (rs, rowNum) -> mapearNotificacao(rs),
                idUsuario
        );
    }

    private Notificacao mapearNotificacao(java.sql.ResultSet rs) throws java.sql.SQLException {
        try {
            Usuario destinatario = new Usuario(
                    rs.getInt("u_id"), rs.getString("u_nome"), rs.getString("u_email"),
                    rs.getString("u_senha"), rs.getString("u_desc"),
                    rs.getTimestamp("u_data") != null ? rs.getTimestamp("u_data").toLocalDateTime() : null
            );
            int id = rs.getInt("n_id");
            String tipo = rs.getString("n_tipo");
            String msg = rs.getString("n_msg");
            boolean lida = rs.getBoolean("n_lida");
            Timestamp ts = rs.getTimestamp("n_data");
            Integer refId = rs.getObject("n_ref") != null ? rs.getInt("n_ref") : null;

            Notificacao notificacao;
            if ("MENSAGEM".equalsIgnoreCase(tipo)) {
                notificacao = new NotificacaoMensagem(id, destinatario);
            } else if ("AVALIACAO".equalsIgnoreCase(tipo)) {
                notificacao = new NotificacaoAvaliacao(id, destinatario);
            } else {
                notificacao = new NotificacaoTroca(id, destinatario);
            }
            notificacao.definirDadosPersistidos(id, ts != null ? ts.toLocalDateTime() : null, lida, refId, msg);
            return notificacao;
        } catch (UsuarioInvalidoException | NotificacaoInvalidaException e) {
            throw new IllegalStateException("Erro ao mapear notificação do banco: " + e.getMessage(), e);
        }
    }
}

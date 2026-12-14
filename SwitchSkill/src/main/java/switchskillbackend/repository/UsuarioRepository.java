package switchskillbackend.repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import switchskillbackend.exception.HabilidadeInvalidaException;
import switchskillbackend.exception.UsuarioInvalidoException;
import switchskillbackend.model.Habilidade;
import switchskillbackend.model.Usuario;

@Repository
public class UsuarioRepository {

    private final JdbcTemplate jdbc;

    public UsuarioRepository() {
        this.jdbc = JdbcSupport.criarJdbcTemplate(null);
    }

    @Autowired
    public UsuarioRepository(DataSource dataSource) {
        this.jdbc = JdbcSupport.criarJdbcTemplate(dataSource);
    }

    public boolean salvar(Usuario usuario) {
        if (usuario == null || (usuario.getId() > 0 && buscarPorId(usuario.getId()) != null)) {
            return false;
        }
        if (buscarPorEmail(usuario.getEmail()) != null) {
            return false;
        }

        String sql = "INSERT INTO usuario (nome, email, senha, descricao) VALUES (?, ?, ?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();

        int rows = jdbc.update(conn -> {
            PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, usuario.getNome());
            ps.setString(2, usuario.getEmail());
            ps.setString(3, usuario.getSenha());
            ps.setString(4, usuario.getDescricao());
            return ps;
        }, keyHolder);

        if (rows > 0 && keyHolder.getKey() != null) {
            usuario.definirId(keyHolder.getKey().intValue());
            return true;
        }
        return false;
    }

    public Usuario buscarPorId(int id) {
        if (id <= 0) {
            return null;
        }

        List<Usuario> lista = jdbc.query(
                "SELECT id, nome, email, senha, descricao, data_cadastro FROM usuario WHERE id = ?",
                (rs, rowNum) -> mapearUsuario(
                        rs.getInt("id"),
                        rs.getString("nome"),
                        rs.getString("email"),
                        rs.getString("senha"),
                        rs.getString("descricao"),
                        rs.getTimestamp("data_cadastro")
                ),
                id
        );

        if (lista.isEmpty()) {
            return null;
        }

        Usuario usuario = lista.get(0);
        carregarHabilidades(List.of(usuario));
        return usuario;
    }

    public Usuario buscarPorEmail(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }
        String emailLimpo = email.trim().toLowerCase();

        List<Usuario> lista = jdbc.query(
                "SELECT id, nome, email, senha, descricao, data_cadastro FROM usuario WHERE LOWER(email) = ?",
                (rs, rowNum) -> mapearUsuario(
                        rs.getInt("id"),
                        rs.getString("nome"),
                        rs.getString("email"),
                        rs.getString("senha"),
                        rs.getString("descricao"),
                        rs.getTimestamp("data_cadastro")
                ),
                emailLimpo
        );

        if (lista.isEmpty()) {
            return null;
        }

        Usuario usuario = lista.get(0);
        carregarHabilidades(List.of(usuario));
        return usuario;
    }

    public List<Usuario> listarTodos() {
        List<Usuario> usuarios = jdbc.query(
                "SELECT id, nome, email, senha, descricao, data_cadastro FROM usuario ORDER BY id ASC",
                (rs, rowNum) -> mapearUsuario(
                        rs.getInt("id"),
                        rs.getString("nome"),
                        rs.getString("email"),
                        rs.getString("senha"),
                        rs.getString("descricao"),
                        rs.getTimestamp("data_cadastro")
                )
        );

        carregarHabilidades(usuarios);
        return usuarios;
    }

    public boolean removerPorId(int id) {
        if (id <= 0) {
            return false;
        }
        int rows = jdbc.update("DELETE FROM usuario WHERE id = ?", id);
        return rows > 0;
    }

    public boolean atualizar(Usuario usuario) {
        if (usuario == null || usuario.getId() <= 0) {
            return false;
        }

        Usuario existente = buscarPorEmail(usuario.getEmail());
        if (existente != null && existente.getId() != usuario.getId()) {
            return false;
        }

        int rows = jdbc.update(
                "UPDATE usuario SET nome = ?, email = ?, descricao = ? WHERE id = ?",
                usuario.getNome(),
                usuario.getEmail(),
                usuario.getDescricao(),
                usuario.getId()
        );
        return rows > 0;
    }

    public boolean atualizarSenhaHash(int usuarioId, String senhaHash) {
        if (usuarioId <= 0 || senhaHash == null || senhaHash.isBlank()) {
            return false;
        }
        int rows = jdbc.update("UPDATE usuario SET senha = ? WHERE id = ?", senhaHash, usuarioId);
        return rows > 0;
    }

    public boolean adicionarHabilidade(int usuarioId, int habilidadeId, String tipo) {
        if (usuarioId <= 0 || habilidadeId <= 0 || tipo == null) {
            return false;
        }
        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM usuario_habilidade WHERE usuario_id = ? AND habilidade_id = ? AND tipo = ?",
                Integer.class,
                usuarioId, habilidadeId, tipo
        );
        if (count != null && count > 0) {
            return true;
        }
        int rows = jdbc.update(
                "INSERT INTO usuario_habilidade (usuario_id, habilidade_id, tipo) VALUES (?, ?, ?)",
                usuarioId, habilidadeId, tipo
        );
        return rows > 0;
    }

    public boolean removerHabilidade(int usuarioId, int habilidadeId, String tipo) {
        if (usuarioId <= 0 || habilidadeId <= 0 || tipo == null) {
            return false;
        }
        int rows = jdbc.update(
                "DELETE FROM usuario_habilidade WHERE usuario_id = ? AND habilidade_id = ? AND tipo = ?",
                usuarioId, habilidadeId, tipo
        );
        return rows > 0;
    }

    private void carregarHabilidades(List<Usuario> usuarios) {
        if (usuarios == null || usuarios.isEmpty()) {
            return;
        }

        Map<Integer, Usuario> mapa = new HashMap<>();
        for (Usuario u : usuarios) {
            mapa.put(u.getId(), u);
        }

        String placeholders = String.join(",", usuarios.stream().map(u -> "?").toList());
        Object[] ids = usuarios.stream().map(Usuario::getId).toArray();

        String sql = "SELECT uh.usuario_id, uh.tipo, h.id, h.nome, h.categoria, h.nivel "
                + "FROM usuario_habilidade uh "
                + "INNER JOIN habilidade h ON h.id = uh.habilidade_id "
                + "WHERE uh.usuario_id IN (" + placeholders + ") "
                + "ORDER BY h.categoria, h.nome";

        jdbc.query(sql, rs -> {
            int usuarioId = rs.getInt("usuario_id");
            Usuario u = mapa.get(usuarioId);
            if (u != null) {
                try {
                    Habilidade h = new Habilidade(
                            rs.getInt("id"),
                            rs.getString("nome"),
                            rs.getString("categoria"),
                            rs.getString("nivel")
                    );
                    String tipo = rs.getString("tipo");
                    if ("OFERECE".equalsIgnoreCase(tipo)) {
                        u.adicionarHabilidadeOferecida(h);
                    } else if ("DESEJA_APRENDER".equalsIgnoreCase(tipo)) {
                        u.adicionarHabilidadeDesejada(h);
                    }
                } catch (HabilidadeInvalidaException ignored) {
                }
            }
        }, ids);
    }

    private Usuario mapearUsuario(int id, String nome, String email, String senha, String descricao, Timestamp ts) {
        try {
            LocalDateTime dt = ts != null ? ts.toLocalDateTime() : LocalDateTime.now();
            return new Usuario(id, nome, email, senha, descricao, dt);
        } catch (UsuarioInvalidoException e) {
            throw new IllegalStateException("Registro de usuário inválido no banco: " + e.getMessage(), e);
        }
    }
}

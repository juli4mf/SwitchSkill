package switchskillbackend.repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import switchskillbackend.exception.HabilidadeInvalidaException;
import switchskillbackend.model.Habilidade;

@Repository
public class HabilidadeRepository {

    private final JdbcTemplate jdbc;

    public HabilidadeRepository() {
        this.jdbc = JdbcSupport.criarJdbcTemplate(null);
    }

    @Autowired
    public HabilidadeRepository(DataSource dataSource) {
        this.jdbc = JdbcSupport.criarJdbcTemplate(dataSource);
    }

    public boolean salvar(Habilidade habilidade) {
        if (habilidade == null || (habilidade.getId() > 0 && buscarPorId(habilidade.getId()) != null)) {
            return false;
        }

        Integer duplicada = jdbc.queryForObject(
                "SELECT COUNT(*) FROM habilidade WHERE LOWER(nome) = LOWER(?) AND LOWER(categoria) = LOWER(?)",
                Integer.class,
                habilidade.getNome(),
                habilidade.getCategoria()
        );
        if (duplicada != null && duplicada > 0) {
            return false;
        }

        String sql = "INSERT INTO habilidade (nome, categoria, nivel) VALUES (?, ?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();

        int rows = jdbc.update(conn -> {
            PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, habilidade.getNome());
            ps.setString(2, habilidade.getCategoria());
            ps.setString(3, habilidade.getNivel());
            return ps;
        }, keyHolder);

        if (rows > 0 && keyHolder.getKey() != null) {
            habilidade.definirId(keyHolder.getKey().intValue());
            return true;
        }
        return false;
    }

    public Habilidade buscarPorId(int id) {
        if (id <= 0) {
            return null;
        }
        List<Habilidade> lista = jdbc.query(
                "SELECT id, nome, categoria, nivel FROM habilidade WHERE id = ?",
                (rs, rowNum) -> mapearHabilidade(
                        rs.getInt("id"),
                        rs.getString("nome"),
                        rs.getString("categoria"),
                        rs.getString("nivel")
                ),
                id
        );
        return lista.isEmpty() ? null : lista.get(0);
    }

    public List<Habilidade> listarTodos() {
        return jdbc.query(
                "SELECT id, nome, categoria, nivel FROM habilidade ORDER BY categoria ASC, nome ASC",
                (rs, rowNum) -> mapearHabilidade(
                        rs.getInt("id"),
                        rs.getString("nome"),
                        rs.getString("categoria"),
                        rs.getString("nivel")
                )
        );
    }

    public boolean removerPorId(int id) {
        if (id <= 0) {
            return false;
        }
        int rows = jdbc.update("DELETE FROM habilidade WHERE id = ?", id);
        return rows > 0;
    }

    public boolean atualizar(Habilidade habilidade) {
        if (habilidade == null || habilidade.getId() <= 0) {
            return false;
        }
        Integer duplicada = jdbc.queryForObject(
                "SELECT COUNT(*) FROM habilidade WHERE id <> ? AND LOWER(nome) = LOWER(?) AND LOWER(categoria) = LOWER(?)",
                Integer.class,
                habilidade.getId(),
                habilidade.getNome(),
                habilidade.getCategoria()
        );
        if (duplicada != null && duplicada > 0) {
            return false;
        }

        int rows = jdbc.update(
                "UPDATE habilidade SET nome = ?, categoria = ?, nivel = ? WHERE id = ?",
                habilidade.getNome(),
                habilidade.getCategoria(),
                habilidade.getNivel(),
                habilidade.getId()
        );
        return rows > 0;
    }

    public MapSqlStats contarUsoPorHabilidade(int habilidadeId) {
        Integer oferecem = jdbc.queryForObject(
                "SELECT COUNT(*) FROM usuario_habilidade WHERE habilidade_id = ? AND tipo = 'OFERECE'",
                Integer.class, habilidadeId);
        Integer desejam = jdbc.queryForObject(
                "SELECT COUNT(*) FROM usuario_habilidade WHERE habilidade_id = ? AND tipo = 'DESEJA_APRENDER'",
                Integer.class, habilidadeId);
        return new MapSqlStats(oferecem != null ? oferecem : 0, desejam != null ? desejam : 0);
    }

    public record MapSqlStats(int totalOferecem, int totalDesejam) {
    }

    private Habilidade mapearHabilidade(int id, String nome, String categoria, String nivel) {
        try {
            return new Habilidade(id, nome, categoria, nivel);
        } catch (HabilidadeInvalidaException e) {
            throw new IllegalStateException("Habilidade inválida no banco: " + e.getMessage(), e);
        }
    }
}

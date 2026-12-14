package switchskillbackend.repository;

import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.logging.Logger;
import javax.sql.DataSource;
import org.springframework.jdbc.core.JdbcTemplate;
import switchskillbackend.Conexao;

/**
 * Utilitário interno para suportar injeção do DataSource pelo Spring Boot
 * e fallback compatível com execução direta via Conexao.
 */
final class JdbcSupport {

    private JdbcSupport() {
    }

    static JdbcTemplate criarJdbcTemplate(DataSource dataSource) {
        if (dataSource != null) {
            return new JdbcTemplate(dataSource);
        }
        return new JdbcTemplate(new DataSource() {
            @Override
            public Connection getConnection() throws SQLException {
                Connection conn = Conexao.conectar();
                if (conn == null) {
                    throw new SQLException("Não foi possível conectar ao MySQL.");
                }
                return conn;
            }

            @Override
            public Connection getConnection(String username, String password) throws SQLException {
                return getConnection();
            }

            @Override
            public PrintWriter getLogWriter() {
                return null;
            }

            @Override
            public void setLogWriter(PrintWriter out) {
            }

            @Override
            public void setLoginTimeout(int seconds) {
            }

            @Override
            public int getLoginTimeout() {
                return 0;
            }

            @Override
            public Logger getParentLogger() {
                return Logger.getLogger(Logger.GLOBAL_LOGGER_NAME);
            }

            @Override
            public <T> T unwrap(Class<T> iface) throws SQLException {
                throw new SQLException("Unwrap não suportado.");
            }

            @Override
            public boolean isWrapperFor(Class<?> iface) {
                return false;
            }
        });
    }
}

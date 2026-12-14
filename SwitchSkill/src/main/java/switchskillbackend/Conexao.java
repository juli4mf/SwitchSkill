package switchskillbackend;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Classe utilitária de conexão JDBC com o banco MySQL switchskill_db.
 * Lê URL, usuário e senha exclusivamente de variáveis de ambiente para evitar
 * exposição de credenciais no código-fonte.
 */
public class Conexao {

    private static final String DEFAULT_URL =
            "jdbc:mysql://localhost:3306/switchskill_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Sao_Paulo&characterEncoding=UTF-8";

    public static Connection conectar() {
        String url = obterConfig("DB_URL", DEFAULT_URL);
        String usuario = obterConfig("DB_USER", "root");
        String senha = obterConfig("DB_PASSWORD", "");

        try {
            return DriverManager.getConnection(url, usuario, senha);
        } catch (SQLException e) {
            System.err.println("Erro ao conectar ao MySQL: " + e.getMessage());
            return null;
        }
    }

    private static String obterConfig(String chave, String padrao) {
        String valor = System.getenv(chave);
        if (valor == null || valor.isBlank()) {
            valor = System.getProperty(chave);
        }
        return (valor != null && !valor.isBlank()) ? valor : padrao;
    }
}

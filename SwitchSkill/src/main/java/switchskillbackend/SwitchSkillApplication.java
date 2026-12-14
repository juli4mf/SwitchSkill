package switchskillbackend;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class SwitchSkillApplication {

    public static void main(String[] args) {
        carregarEnvLocal();
        SpringApplication.run(SwitchSkillApplication.class, args);
    }

    /**
     * Carrega variáveis de um arquivo .env local (caso exista) sem sobrescrever
     * variáveis de ambiente já definidas no sistema operacional.
     */
    private static void carregarEnvLocal() {
        List<Path> candidatos = List.of(
                Paths.get(".env"),
                Paths.get("SwitchSkill", ".env")
        );

        for (Path caminho : candidatos) {
            if (Files.isRegularFile(caminho)) {
                try {
                    for (String linha : Files.readAllLines(caminho, StandardCharsets.UTF_8)) {
                        String trimmed = linha.trim();
                        if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                            continue;
                        }
                        int idx = trimmed.indexOf('=');
                        if (idx <= 0) {
                            continue;
                        }
                        String chave = trimmed.substring(0, idx).trim();
                        String valor = trimmed.substring(idx + 1).trim();
                        if ((valor.startsWith("\"") && valor.endsWith("\""))
                                || (valor.startsWith("'") && valor.endsWith("'"))) {
                            valor = valor.substring(1, valor.length() - 1);
                        }
                        if (System.getenv(chave) == null && System.getProperty(chave) == null) {
                            System.setProperty(chave, valor);
                        }
                    }
                    break;
                } catch (IOException ignored) {
                }
            }
        }
    }
}

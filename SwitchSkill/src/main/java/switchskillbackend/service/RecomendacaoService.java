package switchskillbackend.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import switchskillbackend.model.Habilidade;
import switchskillbackend.model.Usuario;
import switchskillbackend.repository.UsuarioRepository;

@Service
public class RecomendacaoService {

    private final UsuarioRepository usuarioRepository;

    @Autowired
    public RecomendacaoService(UsuarioRepository usuarioRepository) {
        if (usuarioRepository == null) {
            throw new IllegalArgumentException("Repositório inválido!");
        }
        this.usuarioRepository = usuarioRepository;
    }

    public List<Usuario> recomendarParceiros(Usuario usuario) {
        return recomendarParceirosDetalhado(usuario).stream()
                .map(RecomendacaoMatch::parceiro)
                .toList();
    }

    public List<RecomendacaoMatch> recomendarParceirosDetalhado(Usuario usuario) {
        List<RecomendacaoMatch> recomendacoes = new ArrayList<>();
        if (usuario == null) {
            return recomendacoes;
        }

        List<Usuario> usuarios = usuarioRepository.listarTodos();
        for (Usuario parceiro : usuarios) {
            if (parceiro.getId() == usuario.getId()) {
                continue;
            }

            List<Habilidade> voceAprende = new ArrayList<>();
            for (Habilidade desejada : usuario.getHabilidadesDesejadas()) {
                for (Habilidade oferecida : parceiro.getHabilidadesOferecidas()) {
                    if (desejada.equals(oferecida) && !voceAprende.contains(oferecida)) {
                        voceAprende.add(oferecida);
                    }
                }
            }

            List<Habilidade> voceEnsina = new ArrayList<>();
            for (Habilidade desejada : parceiro.getHabilidadesDesejadas()) {
                for (Habilidade oferecida : usuario.getHabilidadesOferecidas()) {
                    if (desejada.equals(oferecida) && !voceEnsina.contains(oferecida)) {
                        voceEnsina.add(oferecida);
                    }
                }
            }

            if (!voceAprende.isEmpty() && !voceEnsina.isEmpty()) {
                int totalMatches = voceAprende.size() + voceEnsina.size();
                recomendacoes.add(new RecomendacaoMatch(parceiro, voceEnsina, voceAprende, totalMatches));
            }
        }

        recomendacoes.sort(Comparator.comparingInt(RecomendacaoMatch::pontuacao).reversed());
        return recomendacoes;
    }

    public List<Usuario> pesquisarUsuariosPorHabilidade(Habilidade habilidade) {
        List<Usuario> encontrados = new ArrayList<>();
        if (habilidade == null) {
            return encontrados;
        }
        for (Usuario usuario : usuarioRepository.listarTodos()) {
            if (usuario.getHabilidadesOferecidas().contains(habilidade)) {
                encontrados.add(usuario);
            }
        }
        return encontrados;
    }

    public record RecomendacaoMatch(
            Usuario parceiro,
            List<Habilidade> voceEnsina,
            List<Habilidade> voceAprende,
            int pontuacao) {
    }
}

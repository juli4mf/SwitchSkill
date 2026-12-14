package switchskillbackend.service;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import switchskillbackend.exception.HabilidadeInvalidaException;
import switchskillbackend.model.Habilidade;
import switchskillbackend.repository.HabilidadeRepository;

@Service
public class HabilidadeService {

    private final HabilidadeRepository habilidadeRepository;

    @Autowired
    public HabilidadeService(HabilidadeRepository habilidadeRepository) {
        if (habilidadeRepository == null) {
            throw new IllegalArgumentException("Repositório inválido!");
        }
        this.habilidadeRepository = habilidadeRepository;
    }

    public Habilidade cadastrarHabilidade(Habilidade habilidade) throws HabilidadeInvalidaException {
        if (habilidade == null) {
            throw new HabilidadeInvalidaException("Habilidade inválida!");
        }
        if (!habilidadeRepository.salvar(habilidade)) {
            throw new HabilidadeInvalidaException("Habilidade já existe nesta categoria ou dados inválidos!");
        }
        return habilidade;
    }

    public Habilidade buscarHabilidadePorId(int id) throws HabilidadeInvalidaException {
        if (id <= 0) {
            throw new HabilidadeInvalidaException("ID inválido!");
        }
        Habilidade habilidade = habilidadeRepository.buscarPorId(id);
        if (habilidade == null) {
            throw new HabilidadeInvalidaException("Não foi possível encontrar a habilidade!");
        }
        return habilidade;
    }

    public void removerHabilidade(int id) throws HabilidadeInvalidaException {
        if (id <= 0) {
            throw new HabilidadeInvalidaException("ID inválido!");
        }
        if (!habilidadeRepository.removerPorId(id)) {
            throw new HabilidadeInvalidaException("Não foi possível remover a habilidade!");
        }
    }

    public List<Habilidade> listarHabilidades() {
        return habilidadeRepository.listarTodos();
    }

    public List<Habilidade> pesquisar(String termo, String categoria) {
        String t = termo != null ? termo.trim().toLowerCase() : "";
        String c = categoria != null ? categoria.trim().toLowerCase() : "";
        return habilidadeRepository.listarTodos().stream()
                .filter(h -> (t.isEmpty() || h.getNome().toLowerCase().contains(t)
                        || h.getCategoria().toLowerCase().contains(t))
                        && (c.isEmpty() || h.getCategoria().equalsIgnoreCase(c)))
                .toList();
    }

    public HabilidadeRepository.MapSqlStats obterEstatisticasUso(int habilidadeId) {
        return habilidadeRepository.contarUsoPorHabilidade(habilidadeId);
    }
}

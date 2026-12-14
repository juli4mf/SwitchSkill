package switchskillbackend.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import switchskillbackend.dto.ApiDtos.HabilidadeDto;
import switchskillbackend.repository.AvaliacaoRepository;
import switchskillbackend.repository.TrocaRepository;
import switchskillbackend.repository.UsuarioRepository;
import switchskillbackend.service.HabilidadeService;

@RestController
@RequestMapping("/api/public")
public class PublicController {

    private final UsuarioRepository usuarioRepository;
    private final HabilidadeService habilidadeService;
    private final TrocaRepository trocaRepository;
    private final AvaliacaoRepository avaliacaoRepository;

    public PublicController(UsuarioRepository usuarioRepository,
                            HabilidadeService habilidadeService,
                            TrocaRepository trocaRepository,
                            AvaliacaoRepository avaliacaoRepository) {
        this.usuarioRepository = usuarioRepository;
        this.habilidadeService = habilidadeService;
        this.trocaRepository = trocaRepository;
        this.avaliacaoRepository = avaliacaoRepository;
    }

    @GetMapping("/resumo")
    public Map<String, Object> obterResumo() {
        List<HabilidadeDto> populares = habilidadeService.listarHabilidades().stream()
                .map(h -> {
                    var stats = habilidadeService.obterEstatisticasUso(h.getId());
                    return HabilidadeDto.fromWithStats(h, stats.totalOferecem(), stats.totalDesejam());
                })
                .sorted((a, b) -> Integer.compare(b.totalOferecem() + b.totalDesejam(), a.totalOferecem() + a.totalDesejam()))
                .limit(8)
                .toList();

        long trocasConcluidas = trocaRepository.listarTrocas().stream()
                .filter(t -> "CONCLUIDA".equalsIgnoreCase(t.getStatus()))
                .count();

        Map<String, Object> payload = new HashMap<>();
        payload.put("totalUsuarios", usuarioRepository.listarTodos().size());
        payload.put("totalHabilidades", habilidadeService.listarHabilidades().size());
        payload.put("trocasConcluidas", trocasConcluidas);
        payload.put("totalAvaliacoes", avaliacaoRepository.listarTodas().size());
        payload.put("habilidadesPopulares", populares);
        return payload;
    }
}

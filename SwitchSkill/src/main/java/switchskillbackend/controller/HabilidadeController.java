package switchskillbackend.controller;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import switchskillbackend.dto.ApiDtos.CreateSkillRequest;
import switchskillbackend.dto.ApiDtos.HabilidadeDto;
import switchskillbackend.exception.HabilidadeInvalidaException;
import switchskillbackend.model.Habilidade;
import switchskillbackend.service.HabilidadeService;

@RestController
@RequestMapping("/api/habilidades")
public class HabilidadeController {

    private final HabilidadeService habilidadeService;

    public HabilidadeController(HabilidadeService habilidadeService) {
        this.habilidadeService = habilidadeService;
    }

    @GetMapping
    public List<HabilidadeDto> listar(
            @RequestParam(required = false) String termo,
            @RequestParam(required = false) String categoria) {
        return habilidadeService.pesquisar(termo, categoria).stream()
                .map(h -> {
                    var stats = habilidadeService.obterEstatisticasUso(h.getId());
                    return HabilidadeDto.fromWithStats(h, stats.totalOferecem(), stats.totalDesejam());
                })
                .toList();
    }

    @GetMapping("/categorias")
    public List<String> listarCategorias() {
        return habilidadeService.listarHabilidades().stream()
                .map(Habilidade::getCategoria)
                .distinct()
                .sorted(String::compareToIgnoreCase)
                .toList();
    }

    @GetMapping("/{id}")
    public HabilidadeDto buscarPorId(@PathVariable int id) throws HabilidadeInvalidaException {
        Habilidade h = habilidadeService.buscarHabilidadePorId(id);
        var stats = habilidadeService.obterEstatisticasUso(h.getId());
        return HabilidadeDto.fromWithStats(h, stats.totalOferecem(), stats.totalDesejam());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public HabilidadeDto criar(@RequestBody CreateSkillRequest body) throws HabilidadeInvalidaException {
        if (body == null) {
            throw new HabilidadeInvalidaException("Dados da habilidade não informados.");
        }
        Habilidade nova = habilidadeService.cadastrarHabilidade(
                new Habilidade(body.nome(), body.categoria(), body.nivel())
        );
        return HabilidadeDto.fromWithStats(nova, 0, 0);
    }
}

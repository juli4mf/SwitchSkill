package switchskillbackend.controller;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import switchskillbackend.config.TokenService;
import switchskillbackend.dto.ApiDtos.AuthResponse;
import switchskillbackend.dto.ApiDtos.LoginRequest;
import switchskillbackend.dto.ApiDtos.RegisterRequest;
import switchskillbackend.dto.ApiDtos.UsuarioResumoDto;
import switchskillbackend.exception.UsuarioInvalidoException;
import switchskillbackend.model.Usuario;
import switchskillbackend.service.AvaliacaoService;
import switchskillbackend.service.UsuarioService;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UsuarioService usuarioService;
    private final AvaliacaoService avaliacaoService;
    private final TokenService tokenService;

    public AuthController(UsuarioService usuarioService,
                          AvaliacaoService avaliacaoService,
                          TokenService tokenService) {
        this.usuarioService = usuarioService;
        this.avaliacaoService = avaliacaoService;
        this.tokenService = tokenService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse criarConta(@RequestBody RegisterRequest dados) throws UsuarioInvalidoException {
        if (dados == null) {
            throw new UsuarioInvalidoException("Informe os dados para cadastro.");
        }
        Usuario criado = usuarioService.cadastrarUsuario(
                new Usuario(dados.nome(), dados.email(), dados.senha(), dados.descricao())
        );
        return montarResposta(criado);
    }

    @PostMapping("/login")
    public AuthResponse entrar(@RequestBody LoginRequest dados) throws UsuarioInvalidoException {
        if (dados == null) {
            throw new UsuarioInvalidoException("Informe e-mail e senha para entrar.");
        }
        Usuario autenticado = usuarioService.login(dados.email(), dados.senha());
        return montarResposta(autenticado);
    }

    @GetMapping("/me")
    public UsuarioResumoDto perfilAutenticado(HttpServletRequest request) throws UsuarioInvalidoException {
        int id = ControllerSupport.getAuthUserId(request);
        Usuario u = usuarioService.buscarUsuarioPorId(id);
        return converterResumo(u);
    }

    @PostMapping("/logout")
    public Map<String, String> sair() {
        return Map.of("mensagem", "Logout efetuado.");
    }

    private AuthResponse montarResposta(Usuario u) {
        String jwt = tokenService.gerarToken(u.getId(), u.getEmail());
        return new AuthResponse(jwt, converterResumo(u));
    }

    private UsuarioResumoDto converterResumo(Usuario u) {
        int qtd = avaliacaoService.listarAvaliacoesPorUsuario(u.getId()).size();
        double media = avaliacaoService.calcularReputacao(u.getId());
        return UsuarioResumoDto.from(u, true, media, qtd, false);
    }
}

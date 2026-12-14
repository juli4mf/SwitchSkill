package switchskillbackend.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import switchskillbackend.model.Usuario;
import switchskillbackend.repository.UsuarioRepository;

@Component
@Order(1)
public class AuthFilter extends OncePerRequestFilter {

    public static final String ATTR_AUTH_USER_ID = "authUserId";

    private final TokenService tokenService;
    private final UsuarioRepository usuarioRepository;

    public AuthFilter(TokenService tokenService, UsuarioRepository usuarioRepository) {
        this.tokenService = tokenService;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {

        String path = request.getRequestURI();
        String method = request.getMethod();

        if ("OPTIONS".equalsIgnoreCase(method) || !path.startsWith("/api/") || isRotaPublica(path, method)) {
            chain.doFilter(request, response);
            return;
        }

        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            enviarNaoAutorizado(response, "Autenticação necessária. Faça login para continuar.");
            return;
        }

        String token = header.substring(7).trim();
        Integer userId = tokenService.validarEExtrairUsuarioId(token);
        if (userId == null) {
            enviarNaoAutorizado(response, "Sessão expirada ou token inválido. Faça login novamente.");
            return;
        }

        Usuario usuario = usuarioRepository.buscarPorId(userId);
        if (usuario == null) {
            enviarNaoAutorizado(response, "Usuário da sessão não encontrado.");
            return;
        }

        request.setAttribute(ATTR_AUTH_USER_ID, userId);
        chain.doFilter(request, response);
    }

    private boolean isRotaPublica(String path, String method) {
        if (path.equals("/api/auth/login") || path.equals("/api/auth/register")) {
            return true;
        }
        if ("GET".equalsIgnoreCase(method)) {
            return path.startsWith("/api/public/")
                    || path.equals("/api/habilidades")
                    || path.equals("/api/habilidades/categorias");
        }
        return false;
    }

    private void enviarNaoAutorizado(HttpServletResponse response, String mensagem) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        String escapado = mensagem.replace("\"", "\\\"");
        response.getWriter().write("{\"erro\":\"" + escapado + "\"}");
    }
}

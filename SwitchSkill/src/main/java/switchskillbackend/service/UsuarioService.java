package switchskillbackend.service;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import switchskillbackend.config.PasswordUtil;
import switchskillbackend.exception.HabilidadeInvalidaException;
import switchskillbackend.exception.UsuarioInvalidoException;
import switchskillbackend.model.Habilidade;
import switchskillbackend.model.Usuario;
import switchskillbackend.repository.HabilidadeRepository;
import switchskillbackend.repository.UsuarioRepository;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final HabilidadeRepository habilidadeRepository;
    private final PasswordUtil passwordUtil;

    public UsuarioService(UsuarioRepository usuarioRepository) {
        this(usuarioRepository, null, new PasswordUtil());
    }

    @Autowired
    public UsuarioService(UsuarioRepository usuarioRepository,
                          HabilidadeRepository habilidadeRepository,
                          PasswordUtil passwordUtil) {
        if (usuarioRepository == null) {
            throw new IllegalArgumentException("Repositório inválido!");
        }
        this.usuarioRepository = usuarioRepository;
        this.habilidadeRepository = habilidadeRepository;
        this.passwordUtil = passwordUtil != null ? passwordUtil : new PasswordUtil();
    }

    public Usuario cadastrarUsuario(Usuario usuario) throws UsuarioInvalidoException {
        if (usuario == null) {
            throw new UsuarioInvalidoException("Usuário inválido!");
        }
        if (!Usuario.isEmailValido(usuario.getEmail())) {
            throw new UsuarioInvalidoException("E-mail inválido! Informe um endereço como nome@dominio.com.");
        }
        if (usuario.getSenha() == null || usuario.getSenha().length() < 6) {
            throw new UsuarioInvalidoException("A senha deve ter pelo menos 6 caracteres.");
        }
        if (usuarioRepository.buscarPorEmail(usuario.getEmail()) != null) {
            throw new UsuarioInvalidoException("Este e-mail já está cadastrado!");
        }

        if (passwordUtil.needsRehash(usuario.getSenha())) {
            usuario.definirSenhaHash(passwordUtil.hash(usuario.getSenha()));
        }

        if (!usuarioRepository.salvar(usuario)) {
            throw new UsuarioInvalidoException("Não foi possível cadastrar o usuário!");
        }
        return usuarioRepository.buscarPorId(usuario.getId());
    }

    public Usuario login(String email, String senha) throws UsuarioInvalidoException {
        if (email == null || email.isBlank()) {
            throw new UsuarioInvalidoException("Informe seu e-mail.");
        }
        if (senha == null || senha.isBlank()) {
            throw new UsuarioInvalidoException("Informe sua senha.");
        }

        Usuario usuario = usuarioRepository.buscarPorEmail(email);
        if (usuario == null) {
            throw new UsuarioInvalidoException("E-mail ou senha inválidos.");
        }

        if (!passwordUtil.matches(senha, usuario.getSenha())) {
            throw new UsuarioInvalidoException("E-mail ou senha inválidos.");
        }

        // Migra transparentemente senhas legadas do seed.sql para hash BCrypt no primeiro login
        if (passwordUtil.needsRehash(usuario.getSenha())) {
            String novoHash = passwordUtil.hash(senha);
            usuarioRepository.atualizarSenhaHash(usuario.getId(), novoHash);
            usuario.definirSenhaHash(novoHash);
        }

        return usuario;
    }

    public void atualizarPerfil(Usuario usuario) throws UsuarioInvalidoException {
        if (usuario == null) {
            throw new UsuarioInvalidoException("Usuário inválido!");
        }
        if (!Usuario.isEmailValido(usuario.getEmail())) {
            throw new UsuarioInvalidoException("E-mail inválido!");
        }

        Usuario usuarioExistente = usuarioRepository.buscarPorEmail(usuario.getEmail());
        if (usuarioExistente != null && usuarioExistente.getId() != usuario.getId()) {
            throw new UsuarioInvalidoException("E-mail já cadastrado!");
        }

        if (!usuarioRepository.atualizar(usuario)) {
            throw new UsuarioInvalidoException("Usuário não encontrado!");
        }
    }

    public Usuario atualizarDadosPerfil(int usuarioId, String nome, String descricao) throws UsuarioInvalidoException {
        Usuario usuario = buscarUsuarioPorId(usuarioId);
        usuario.setNome(nome);
        usuario.setDescricao(descricao);
        atualizarPerfil(usuario);
        return buscarUsuarioPorId(usuarioId);
    }

    public void alterarSenha(int usuarioId, String senhaAtual, String novaSenha) throws UsuarioInvalidoException {
        if (novaSenha == null || novaSenha.length() < 6) {
            throw new UsuarioInvalidoException("A nova senha deve ter pelo menos 6 caracteres.");
        }
        Usuario usuario = buscarUsuarioPorId(usuarioId);
        if (!passwordUtil.matches(senhaAtual, usuario.getSenha())) {
            throw new UsuarioInvalidoException("A senha atual está incorreta.");
        }
        String novoHash = passwordUtil.hash(novaSenha);
        if (!usuarioRepository.atualizarSenhaHash(usuarioId, novoHash)) {
            throw new UsuarioInvalidoException("Não foi possível atualizar a senha.");
        }
    }

    public Usuario adicionarHabilidade(int usuarioId, int habilidadeId, String tipo)
            throws UsuarioInvalidoException, HabilidadeInvalidaException {
        Usuario usuario = buscarUsuarioPorId(usuarioId);
        if (habilidadeRepository == null) {
            throw new IllegalStateException("Repositório de habilidades não configurado.");
        }
        Habilidade habilidade = habilidadeRepository.buscarPorId(habilidadeId);
        if (habilidade == null) {
            throw new HabilidadeInvalidaException("Habilidade não encontrada!");
        }
        String tipoNormalizado = normalizarTipoHabilidade(tipo);
        if (!usuarioRepository.adicionarHabilidade(usuario.getId(), habilidade.getId(), tipoNormalizado)) {
            throw new HabilidadeInvalidaException("Não foi possível associar a habilidade.");
        }
        return buscarUsuarioPorId(usuarioId);
    }

    public Usuario removerHabilidade(int usuarioId, int habilidadeId, String tipo)
            throws UsuarioInvalidoException, HabilidadeInvalidaException {
        buscarUsuarioPorId(usuarioId);
        String tipoNormalizado = normalizarTipoHabilidade(tipo);
        usuarioRepository.removerHabilidade(usuarioId, habilidadeId, tipoNormalizado);
        return buscarUsuarioPorId(usuarioId);
    }

    private String normalizarTipoHabilidade(String tipo) throws HabilidadeInvalidaException {
        if (tipo == null) {
            throw new HabilidadeInvalidaException("Tipo de associação inválido!");
        }
        String t = tipo.trim().toUpperCase();
        if (!"OFERECE".equals(t) && !"DESEJA_APRENDER".equals(t)) {
            throw new HabilidadeInvalidaException("Tipo deve ser OFERECE ou DESEJA_APRENDER.");
        }
        return t;
    }

    public Usuario buscarUsuarioPorId(int id) throws UsuarioInvalidoException {
        if (id <= 0) {
            throw new UsuarioInvalidoException("ID inválido!");
        }
        Usuario usuario = usuarioRepository.buscarPorId(id);
        if (usuario == null) {
            throw new UsuarioInvalidoException("Usuário inexistente.");
        }
        return usuario;
    }

    public void removerUsuario(int id) throws UsuarioInvalidoException {
        if (id <= 0) {
            throw new UsuarioInvalidoException("ID inválido!");
        }
        if (!usuarioRepository.removerPorId(id)) {
            throw new UsuarioInvalidoException("Usuário inexistente!");
        }
    }

    public List<Usuario> listarUsuarios() {
        return usuarioRepository.listarTodos();
    }

    public List<Usuario> pesquisarUsuarios(String termo, Integer habilidadeId, String categoria) {
        String filtro = termo != null ? termo.trim().toLowerCase() : "";
        String cat = categoria != null ? categoria.trim().toLowerCase() : "";

        return usuarioRepository.listarTodos().stream()
                .filter(u -> {
                    if (!filtro.isEmpty()) {
                        boolean bateNome = u.getNome().toLowerCase().contains(filtro)
                                || (u.getDescricao() != null && u.getDescricao().toLowerCase().contains(filtro));
                        boolean bateHab = u.getHabilidadesOferecidas().stream()
                                        .anyMatch(h -> h.getNome().toLowerCase().contains(filtro))
                                || u.getHabilidadesDesejadas().stream()
                                        .anyMatch(h -> h.getNome().toLowerCase().contains(filtro));
                        if (!bateNome && !bateHab) {
                            return false;
                        }
                    }
                    if (habilidadeId != null && habilidadeId > 0) {
                        boolean oferece = u.getHabilidadesOferecidas().stream()
                                .anyMatch(h -> h.getId() == habilidadeId);
                        if (!oferece) {
                            return false;
                        }
                    }
                    if (!cat.isEmpty()) {
                        boolean ofereceCat = u.getHabilidadesOferecidas().stream()
                                .anyMatch(h -> h.getCategoria().equalsIgnoreCase(cat));
                        if (!ofereceCat) {
                            return false;
                        }
                    }
                    return true;
                })
                .toList();
    }
}

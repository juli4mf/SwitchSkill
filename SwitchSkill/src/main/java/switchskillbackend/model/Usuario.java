package switchskillbackend.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import switchskillbackend.exception.UsuarioInvalidoException;

public class Usuario {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private int id;
    private String nome;
    private String email;
    private String senha;
    private String descricao;
    private LocalDateTime dataCadastro;
    private List<Habilidade> habilidadesOferecidas = new ArrayList<>();
    private List<Habilidade> habilidadesDesejadas = new ArrayList<>();

    public Usuario(String nome, String email, String senha, String descricao) throws UsuarioInvalidoException {
        validarDados(nome, email, senha);
        this.nome = nome.trim();
        this.email = email.trim().toLowerCase();
        this.senha = senha;
        this.descricao = descricao != null ? descricao.trim() : "";
        this.dataCadastro = LocalDateTime.now();
    }

    public Usuario(int id, String nome, String email, String senha, String descricao) throws UsuarioInvalidoException {
        this(id, nome, email, senha, descricao, LocalDateTime.now());
    }

    public Usuario(int id, String nome, String email, String senha, String descricao, LocalDateTime dataCadastro)
            throws UsuarioInvalidoException {
        validarDados(nome, email, senha);
        if (id <= 0) {
            throw new UsuarioInvalidoException("ID inválido!");
        }
        this.id = id;
        this.nome = nome.trim();
        this.email = email.trim().toLowerCase();
        this.senha = senha;
        this.descricao = descricao != null ? descricao : "";
        this.dataCadastro = dataCadastro != null ? dataCadastro : LocalDateTime.now();
    }

    public int getId() {
        return id;
    }

    public void definirId(int id) {
        if (id > 0 && this.id <= 0) {
            this.id = id;
        }
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) throws UsuarioInvalidoException {
        if (nome == null || nome.isBlank()) {
            throw new UsuarioInvalidoException("Nome inválido!");
        }
        this.nome = nome.trim();
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) throws UsuarioInvalidoException {
        if (!isEmailValido(email)) {
            throw new UsuarioInvalidoException("Email inválido!");
        }
        this.email = email.trim().toLowerCase();
    }

    public String getSenha() {
        return senha;
    }

    public void definirSenhaHash(String senhaHash) throws UsuarioInvalidoException {
        if (senhaHash == null || senhaHash.isBlank()) {
            throw new UsuarioInvalidoException("Senha inválida!");
        }
        this.senha = senhaHash;
    }

    public boolean verificarSenha(String senha) {
        return this.senha != null && this.senha.equals(senha);
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao != null ? descricao.trim() : "";
    }

    public LocalDateTime getDataCadastro() {
        return dataCadastro;
    }

    public void setDataCadastro(LocalDateTime dataCadastro) {
        this.dataCadastro = dataCadastro;
    }

    public List<Habilidade> getHabilidadesOferecidas() {
        return new ArrayList<>(habilidadesOferecidas);
    }

    public List<Habilidade> getHabilidadesDesejadas() {
        return new ArrayList<>(habilidadesDesejadas);
    }

    private void validarDados(String nome, String email, String senha) throws UsuarioInvalidoException {
        if (nome == null || nome.isBlank()) {
            throw new UsuarioInvalidoException("Nome inválido!");
        }
        if (!isEmailValido(email)) {
            throw new UsuarioInvalidoException("Email inválido!");
        }
        if (senha == null || senha.isBlank()) {
            throw new UsuarioInvalidoException("Senha inválida!");
        }
    }

    public static boolean isEmailValido(String email) {
        return email != null && !email.isBlank() && EMAIL_PATTERN.matcher(email.trim()).matches();
    }

    public void adicionarHabilidadeOferecida(Habilidade habilidade) {
        if (habilidade != null && !habilidadesOferecidas.contains(habilidade)) {
            habilidadesOferecidas.add(habilidade);
        }
    }

    public void adicionarHabilidadeDesejada(Habilidade habilidade) {
        if (habilidade != null && !habilidadesDesejadas.contains(habilidade)) {
            habilidadesDesejadas.add(habilidade);
        }
    }

    public void removerHabilidadeOferecida(Habilidade habilidade) {
        habilidadesOferecidas.remove(habilidade);
    }

    public void removerHabilidadeDesejada(Habilidade habilidade) {
        habilidadesDesejadas.remove(habilidade);
    }

    public void exibirInfo() {
        System.out.println("ID: " + id);
        System.out.println("Nome: " + nome);
        System.out.println("Email: " + email);
        System.out.println("Descrição: " + descricao);
        System.out.println("Habilidades Oferecidas: " + habilidadesOferecidas);
        System.out.println("Habilidades Desejadas: " + habilidadesDesejadas);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        Usuario outro = (Usuario) obj;
        return id > 0 && id == outro.id;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(id);
    }
}

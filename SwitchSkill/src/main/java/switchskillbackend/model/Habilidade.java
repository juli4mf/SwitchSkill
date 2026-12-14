package switchskillbackend.model;

import switchskillbackend.exception.HabilidadeInvalidaException;

public class Habilidade {
    private int id;
    private String nome;
    private String categoria;
    private String nivel;

    public Habilidade(String nome, String categoria, String nivel) throws HabilidadeInvalidaException {
        validarCampos(nome, categoria, nivel);
        this.nome = nome.trim();
        this.categoria = categoria.trim();
        this.nivel = nivel.trim();
    }

    public Habilidade(int id, String nome, String categoria, String nivel) throws HabilidadeInvalidaException {
        if (id <= 0) {
            throw new HabilidadeInvalidaException("ID inválido!");
        }
        validarCampos(nome, categoria, nivel);
        this.id = id;
        this.nome = nome.trim();
        this.categoria = categoria.trim();
        this.nivel = nivel.trim();
    }

    private void validarCampos(String nome, String categoria, String nivel) throws HabilidadeInvalidaException {
        if (nome == null || nome.isBlank()) {
            throw new HabilidadeInvalidaException("Nome inválido!");
        }
        if (categoria == null || categoria.isBlank()) {
            throw new HabilidadeInvalidaException("Categoria inválida!");
        }
        if (nivel == null || nivel.isBlank()) {
            throw new HabilidadeInvalidaException("Nível inválido!");
        }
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

    public void setNome(String nome) throws HabilidadeInvalidaException {
        if (nome == null || nome.isBlank()) {
            throw new HabilidadeInvalidaException("Nome inválido!");
        }
        this.nome = nome.trim();
    }

    public String getCategoria() {
        return categoria;
    }

    public void setCategoria(String categoria) throws HabilidadeInvalidaException {
        if (categoria == null || categoria.isBlank()) {
            throw new HabilidadeInvalidaException("Categoria inválida!");
        }
        this.categoria = categoria.trim();
    }

    public String getNivel() {
        return nivel;
    }

    public void setNivel(String nivel) throws HabilidadeInvalidaException {
        if (nivel == null || nivel.isBlank()) {
            throw new HabilidadeInvalidaException("Nível inválido!");
        }
        this.nivel = nivel.trim();
    }

    @Override
    public String toString() {
        return nome + " (" + categoria + " - " + nivel + ")";
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }
        Habilidade outra = (Habilidade) obj;
        return id > 0 && id == outra.id;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(id);
    }
}

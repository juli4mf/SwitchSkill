# SwitchSkill — Plataforma Colaborativa de Troca de Habilidades

> *"Compartilhe o que você sabe. Descubra o que pode aprender."*

O **SwitchSkill** é uma aplicação web Full Stack desenvolvida para conectar pessoas que desejam ensinar habilidades que dominam com pessoas interessadas em aprender novos conhecimentos, com recomendação automática de compatibilidade mútua, solicitações de troca, acompanhamento, chat integrado, notificações e avaliações.

---

## 1. Tecnologias Utilizadas

- **Back-end:** Java 21, Spring Boot 3.4.3 (`spring-boot-starter-web`, `spring-boot-starter-jdbc`), Spring Security Crypto (`BCryptPasswordEncoder`), tokens HMAC-SHA256.
- **Banco de Dados:** MySQL 8.0+ (`switchskill_db`) com `JdbcTemplate` e suporte legado via `Conexao.java`.
- **Front-end:** HTML5, CSS3 (Design System próprio com modo claro e modo escuro persistido em `localStorage`), JavaScript ES6+ modular consumindo a API REST.
- **Testes:** JUnit 5, Mockito e Spring Boot `MockMvc`.

---

## 2. Estrutura do Projeto

```text
trabalho - poo/
├── database/
│   ├── schema.sql                # Criação do banco switchskill_db, 8 tabelas, índices e triggers
│   ├── seed.sql                  # Carga inicial de dados de demonstração
│   ├── queries.sql               # Consultas SQL de validação e match
│   └── MODELAGEM.md              # Documentação DER e dicionário de dados
└── SwitchSkill/
    ├── pom.xml                   # Configuração Maven e dependências Spring Boot + MySQL
    ├── mvnw.cmd                  # Maven Wrapper para Windows
    ├── .env.example              # Modelo de variáveis de ambiente
    └── src/
        ├── main/
        │   ├── java/switchskillbackend/
        │   │   ├── SwitchSkillApplication.java
        │   │   ├── Conexao.java
        │   │   ├── config/       # AuthFilter, CorsConfig, PasswordUtil, TokenService
        │   │   ├── controller/   # AuthController, PublicController, UsuarioController,
        │   │   │                 # HabilidadeController, RecomendacaoController,
        │   │   │                 # SolicitacaoController, TrocaController, MensagemController,
        │   │   │                 # NotificacaoController, AvaliacaoController
        │   │   ├── dto/          # ApiDtos (records de entrada e saída REST)
        │   │   ├── exception/    # Exceções de domínio e GlobalExceptionHandler
        │   │   ├── model/        # Entidades POO e hierarquia polimórfica Notificacao
        │   │   ├── repository/   # Persistência JDBC parametrizada no MySQL
        │   │   └── service/      # Regras de negócio, match, hash de senha e notificações
        │   └── resources/
        │       ├── application.properties
        │       └── static/       # Front-end completo (HTML, CSS e módulos JS)
        │           ├── index.html
        │           ├── css/styles.css
        │           └── js/
        │               ├── app.js
        │               ├── api/apiClient.js
        │               ├── state/store.js
        │               ├── utils/ui.js
        │               ├── components/
        │               └── pages/
        └── test/java/switchskillbackend/
            └── SwitchSkillApiTests.java
```

---


## 3. Diagrama de Classes

O diagrama abaixo representa as principais classes do sistema SwitchSkill, seus atributos e os relacionamentos entre elas, incluindo a aplicação dos conceitos de herança e polimorfismo.

```mermaid
classDiagram
    class Usuario {
        -int id
        -String nome
        -String email
        -String senha
        -String descricao
        -LocalDateTime dataCadastro
        -List~Habilidade~ habilidadesOferecidas
        -List~Habilidade~ habilidadesDesejadas
        +adicionarHabilidadeOferecida()
        +adicionarHabilidadeDesejada()
        +removerHabilidadeOferecida()
        +removerHabilidadeDesejada()
        +verificarSenha()
    }

    class Habilidade {
        -int id
        -String nome
        -String categoria
        -String nivel
        +setNome()
        +setCategoria()
        +setNivel()
    }

    class SolicitacaoTroca {
        -int id
        -String status
        -LocalDateTime dataSolicitacao
        +responderSolicitacao()
    }

    class Troca {
        -int id
        -String status
        -LocalDateTime dataInicio
        -LocalDateTime dataConclusao
        +setStatus()
    }

    class Avaliacao {
        -int id
        -double nota
        -String comentario
        -LocalDateTime dataAvaliacao
    }

    class Mensagem {
        -int id
        -String conteudo
        -LocalDateTime dataEnvio
        -boolean lida
        +marcarComoLida()
    }

    class Notificacao {
        <<abstract>>
        -int id
        -LocalDateTime dataEnvio
        -boolean lida
        -Integer referenciaId
        -String mensagemPersonalizada
        +marcarComoLida()
        +obterTextoExibicao()
        +getTipo()*
        +gerarMensagem()*
    }

    class NotificacaoMensagem {
        +getTipo()
        +gerarMensagem()
    }

    class NotificacaoTroca {
        +getTipo()
        +gerarMensagem()
    }

    class NotificacaoAvaliacao {
        +getTipo()
        +gerarMensagem()
    }

    Usuario "0..*" -- "0..*" Habilidade : oferece
    Usuario "0..*" -- "0..*" Habilidade : deseja

    Usuario "1" <-- "0..*" SolicitacaoTroca : solicitante
    Usuario "1" <-- "0..*" SolicitacaoTroca : destinatario

    Habilidade "1" <-- "0..*" SolicitacaoTroca : habilidadeOferecida
    Habilidade "1" <-- "0..*" SolicitacaoTroca : habilidadeDesejada

    SolicitacaoTroca "1" <-- "0..1" Troca : origina

    Usuario "1" <-- "0..*" Avaliacao : avaliador
    Usuario "1" <-- "0..*" Avaliacao : avaliado
    Troca "1" <-- "0..*" Avaliacao : recebe

    Usuario "1" <-- "0..*" Mensagem : remetente
    Usuario "1" <-- "0..*" Mensagem : destinatario

    Usuario "1" <-- "0..*" Notificacao : destinatario

    Notificacao <|-- NotificacaoMensagem
    Notificacao <|-- NotificacaoTroca
    Notificacao <|-- NotificacaoAvaliacao
```

## 3. Configuração do Banco de Dados

Certifique-se de que o banco `switchskill_db` já foi criado no MySQL com `database/schema.sql` e populado com `database/seed.sql`.

> **Importante:** Não execute `schema.sql` ou `seed.sql` novamente em um banco que já contém dados em uso, pois o `schema.sql` recria as tabelas.

---

## 4. Variáveis de Ambiente

Copie `SwitchSkill/.env.example` para `SwitchSkill/.env` (arquivo ignorado pelo Git) ou configure as variáveis no sistema operacional:

```env
DB_URL=jdbc:mysql://localhost:3306/switchskill_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Sao_Paulo&characterEncoding=UTF-8
DB_USER=root
DB_PASSWORD=sua_senha_mysql_aqui
SERVER_PORT=8080
AUTH_SECRET=defina_uma_chave_secreta_forte_com_32_caracteres_ou_mais
CORS_ALLOWED_ORIGINS=http://localhost:8080
```

A classe `SwitchSkillApplication` lê automaticamente um arquivo `.env` local (se presente) sem sobrescrever variáveis já definidas no sistema operacional.

---

## 5. Como Iniciar a Aplicação (Back-end + Front-end)

O back-end Spring Boot serve automaticamente a API REST (`/api/**`) e os arquivos estáticos do front-end (`src/main/resources/static/`).

No diretório `SwitchSkill`, execute:

```powershell
.\mvnw.cmd spring-boot:run
```

Após inicializar, acesse no navegador:

```text
http://localhost:8080
```

### Contas de demonstração (`seed.sql`)

| Usuário | E-mail | Senha inicial |
| :--- | :--- | :--- |
| Ana | `ana@email.com` | `123456` |
| Carlos | `carlos@email.com` | `654321` |
| Lucas | `lucas@email.com` | `123456` |
| Mariana | `mariana@email.com` | `123456` |

> No primeiro login de contas herdadas do `seed.sql`, o back-end converte automaticamente a senha para hash **BCrypt** no MySQL. Novos cadastros já são gravados com BCrypt desde a criação.

---

## 6. Principais Endpoints da API REST

| Recurso | Endpoints |
| :--- | :--- |
| Público | `GET /api/public/resumo` |
| Autenticação | `POST /api/auth/register`, `POST /api/auth/login`, `GET /api/auth/me`, `POST /api/auth/logout` |
| Usuários & Perfil | `GET /api/usuarios`, `GET /api/usuarios/{id}`, `PUT /api/usuarios/me`, `PUT /api/usuarios/me/senha`, `POST /api/usuarios/me/habilidades`, `DELETE /api/usuarios/me/habilidades/{habilidadeId}`, `GET /api/usuarios/me/dashboard` |
| Habilidades | `GET /api/habilidades`, `GET /api/habilidades/categorias`, `GET /api/habilidades/{id}`, `POST /api/habilidades` |
| Recomendações | `GET /api/recomendacoes` |
| Solicitações | `GET /api/solicitacoes`, `POST /api/solicitacoes`, `PATCH /api/solicitacoes/{id}/responder` |
| Trocas | `GET /api/trocas`, `GET /api/trocas/{id}`, `PATCH /api/trocas/{id}/status` |
| Mensagens | `GET /api/mensagens/conversas`, `GET /api/mensagens/conversas/{parceiroId}`, `POST /api/mensagens`, `GET /api/mensagens/nao-lidas` |
| Notificações | `GET /api/notificacoes`, `GET /api/notificacoes/nao-lidas`, `PATCH /api/notificacoes/{id}/lida`, `PATCH /api/notificacoes/todas-lidas` |
| Avaliações | `GET /api/avaliacoes/usuario/{usuarioId}`, `POST /api/avaliacoes` |

---

## 7. Como Testar a Aplicação

### Testes automatizados (JUnit + MockMvc)

No diretório `SwitchSkill`:

```powershell
.\mvnw.cmd test
```

### Testes manuais completos com MySQL

1. Inicie a aplicação com `.\mvnw.cmd spring-boot:run`.
2. Acesse `http://localhost:8080`.
3. Teste o cadastro de um novo usuário ou entre com `ana@email.com` (`123456`).
4. Adicione habilidades em **Habilidades** e verifique as recomendações mútuas em **Encontrar parceiros**.
5. Envie uma solicitação de troca, entre com a conta do parceiro para aceitá-la, troque mensagens em **Mensagens**, conclua a troca em **Minhas trocas** e registre uma avaliação.
6. Alterne entre modo claro e modo escuro e recarregue a página para confirmar a persistência do tema.

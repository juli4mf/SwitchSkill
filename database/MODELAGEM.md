# 📊 Modelagem do Banco de Dados Relacional — SwitchSkill

Este documento detalha o projeto de **Banco de Dados Relacional** da plataforma **SwitchSkill**, integrando os conceitos de **Programação Orientada a Objetos (POO)** com a modelagem relacional formal (**MER/DER**, Normalização até a 3ª Forma Normal e Integridade Referencial).

---

## 📐 1. Diagrama Entidade-Relacionamento (DER)

```mermaid
erDiagram
    USUARIO ||--o{ USUARIO_HABILIDADE : "possui"
    HABILIDADE ||--o{ USUARIO_HABILIDADE : "pertence a"
    
    USUARIO ||--o{ SOLICITACAO_TROCA : "solicita"
    USUARIO ||--o{ SOLICITACAO_TROCA : "recebe"
    HABILIDADE ||--o{ SOLICITACAO_TROCA : "oferecida em"
    HABILIDADE ||--o{ SOLICITACAO_TROCA : "desejada em"
    
    SOLICITACAO_TROCA ||--o| TROCA : "gera"
    
    TROCA ||--o{ AVALIACAO : "origina"
    USUARIO ||--o{ AVALIACAO : "avalia"
    USUARIO ||--o{ AVALIACAO : "recebe avaliacao"
    
    USUARIO ||--o{ MENSAGEM : "envia"
    USUARIO ||--o{ MENSAGEM : "recebe"
    
    USUARIO ||--o{ NOTIFICACAO : "notificado"

    USUARIO {
        int id PK
        varchar nome
        varchar email UK
        varchar senha
        text descricao
        timestamp data_cadastro
    }

    HABILIDADE {
        int id PK
        varchar nome
        varchar categoria
        varchar nivel
    }

    USUARIO_HABILIDADE {
        int id PK
        int usuario_id FK
        int habilidade_id FK
        enum tipo "OFERECE | DESEJA_APRENDER"
    }

    SOLICITACAO_TROCA {
        int id PK
        int solicitante_id FK
        int destinatario_id FK
        int habilidade_oferecida_id FK
        int habilidade_desejada_id FK
        enum status "PENDENTE | ACEITA | RECUSADA"
        timestamp data_solicitacao
    }

    TROCA {
        int id PK
        int solicitacao_id FK,UK
        enum status "EM_ANDAMENTO | CONCLUIDA | CANCELADA"
        timestamp data_inicio
        timestamp data_conclusao
    }

    AVALIACAO {
        int id PK
        int troca_id FK
        int avaliador_id FK
        int avaliado_id FK
        decimal nota "1.0 a 5.0"
        text comentario
        timestamp data_avaliacao
    }

    MENSAGEM {
        int id PK
        int remetente_id FK
        int destinatario_id FK
        text conteudo
        timestamp data_envio
        boolean lida
    }

    NOTIFICACAO {
        int id PK
        int destinatario_id FK
        enum tipo "MENSAGEM | TROCA | AVALIACAO"
        varchar mensagem
        boolean lida
        timestamp data_envio
        int referencia_id
    }
```

---

## 🗄️ 2. Dicionário de Dados

### 2.1. Tabela `usuario`
Representa os participantes da comunidade.
| Coluna | Tipo | Modificadores | Descrição / Regra |
| :--- | :--- | :--- | :--- |
| `id` | `INT` | `PK, AUTO_INCREMENT (inicia em 1001)` | Identificador único do usuário |
| `nome` | `VARCHAR(100)` | `NOT NULL` | Nome completo do usuário (`CHECK TRIM > 0`) |
| `email` | `VARCHAR(150)` | `NOT NULL, UNIQUE` | E-mail de login com formato válido (`CHECK @`) |
| `senha` | `VARCHAR(255)` | `NOT NULL` | Hash da credencial de autenticação |
| `descricao` | `TEXT` | `NULL` | Biografia e apresentação do usuário |
| `data_cadastro` | `TIMESTAMP` | `DEFAULT CURRENT_TIMESTAMP` | Data e hora em que a conta foi criada |

### 2.2. Tabela `habilidade`
Catálogo de competências que podem ser compartilhadas ou aprendidas.
| Coluna | Tipo | Modificadores | Descrição / Regra |
| :--- | :--- | :--- | :--- |
| `id` | `INT` | `PK, AUTO_INCREMENT` | Identificador único da habilidade |
| `nome` | `VARCHAR(100)` | `NOT NULL` | Nome da competência (ex: Java, Design, Espanhol) |
| `categoria` | `VARCHAR(80)` | `NOT NULL` | Área do conhecimento (ex: Programação, Arte) |
| `nivel` | `VARCHAR(50)` | `NOT NULL` | Grau de domínio (Básico, Intermediário, Avançado) |
| *Constraint* | `UNIQUE KEY` | `(nome, categoria)` | Evita cadastros redundantes |

### 2.3. Tabela `usuario_habilidade` (Associativa N:N)
Conecta cada usuário às habilidades que ele domina para ensinar e àquelas que deseja aprender.
| Coluna | Tipo | Modificadores | Descrição / Regra |
| :--- | :--- | :--- | :--- |
| `id` | `INT` | `PK, AUTO_INCREMENT` | Identificador único da vinculação |
| `usuario_id` | `INT` | `FK, NOT NULL` | Chave estrangeira para `usuario(id)` (`ON DELETE CASCADE`) |
| `habilidade_id`| `INT` | `FK, NOT NULL` | Chave estrangeira para `habilidade(id)` (`ON DELETE CASCADE`) |
| `tipo` | `ENUM` | `NOT NULL` | Papel: `'OFERECE'` ou `'DESEJA_APRENDER'` |
| *Constraint* | `UNIQUE KEY` | `(usuario_id, habilidade_id, tipo)` | Um usuário não associa a mesma habilidade duas vezes no mesmo papel |

### 2.4. Tabela `solicitacao_troca`
Formaliza a intenção de troca mútua entre dois usuários.
| Coluna | Tipo | Modificadores | Descrição / Regra |
| :--- | :--- | :--- | :--- |
| `id` | `INT` | `PK, AUTO_INCREMENT` | Identificador da solicitação |
| `solicitante_id` | `INT` | `FK, NOT NULL` | Usuário que enviou a proposta |
| `destinatario_id` | `INT` | `FK, NOT NULL` | Usuário que recebeu a proposta |
| `habilidade_oferecida_id` | `INT` | `FK, NOT NULL` | Habilidade que o solicitante ensinará |
| `habilidade_desejada_id` | `INT` | `FK, NOT NULL` | Habilidade que o destinatário ensinará |
| `status` | `ENUM` | `DEFAULT 'PENDENTE'` | `'PENDENTE'`, `'ACEITA'` ou `'RECUSADA'` |
| `data_solicitacao` | `TIMESTAMP` | `DEFAULT CURRENT_TIMESTAMP` | Data e hora do envio |
| *Constraint* | `CHECK` | `solicitante_id <> destinatario_id` | Proíbe troca de um usuário para ele mesmo |

A tabela também impede solicitações duplicadas enquanto a anterior estiver `PENDENTE` ou `ACEITA`; uma solicitação `RECUSADA` não bloqueia uma nova tentativa. Essa regra é implementada por uma coluna gerada e uma chave `UNIQUE` no MySQL.

### 2.5. Tabela `troca`
Efetivação da mentoria após o aceite da solicitação.
| Coluna | Tipo | Modificadores | Descrição / Regra |
| :--- | :--- | :--- | :--- |
| `id` | `INT` | `PK, AUTO_INCREMENT` | Identificador da troca |
| `solicitacao_id` | `INT` | `FK, NOT NULL, UNIQUE` | 1:1 estrito com a solicitação aceita |
| `status` | `ENUM` | `DEFAULT 'EM_ANDAMENTO'` | `'EM_ANDAMENTO'`, `'CONCLUIDA'` ou `'CANCELADA'` |
| `data_inicio` | `TIMESTAMP` | `DEFAULT CURRENT_TIMESTAMP` | Início das sessões de conhecimento |
| `data_conclusao` | `TIMESTAMP` | `NULL` | Preenchida quando a troca é finalizada |

O `schema.sql` inclui triggers que impedem criar uma troca antes do aceite da solicitação e impedem desfazer o aceite quando a troca já existe.

### 2.6. Tabela `avaliacao`
Feedback e nota registrados quando uma troca é concluída.
| Coluna | Tipo | Modificadores | Descrição / Regra |
| :--- | :--- | :--- | :--- |
| `id` | `INT` | `PK, AUTO_INCREMENT` | Identificador da avaliação |
| `troca_id` | `INT` | `FK, NOT NULL` | Referência à troca concluída |
| `avaliador_id` | `INT` | `FK, NOT NULL` | Participante que emitiu a nota |
| `avaliado_id` | `INT` | `FK, NOT NULL` | Participante que recebeu a nota |
| `nota` | `DECIMAL(3,1)` | `NOT NULL` | Nota de 1.0 a 5.0 estrelas (`CHECK >= 1.0 AND <= 5.0`) |
| `comentario` | `TEXT` | `NULL` | Depoimento sobre a experiência de troca |
| `data_avaliacao` | `TIMESTAMP` | `DEFAULT CURRENT_TIMESTAMP` | Momento em que a nota foi gravada |
| *Constraint* | `UNIQUE KEY` | `(troca_id, avaliador_id)` | Impede avaliação duplicada para a mesma troca |

O `schema.sql` também inclui triggers que exigem que a troca esteja concluída e que avaliador e avaliado sejam os dois participantes daquela troca.

### 2.7. Tabela `mensagem`
Comunicação direta entre os participantes.
| Coluna | Tipo | Modificadores | Descrição / Regra |
| :--- | :--- | :--- | :--- |
| `id` | `INT` | `PK, AUTO_INCREMENT` | Identificador da mensagem |
| `remetente_id` | `INT` | `FK, NOT NULL` | Quem enviou a mensagem |
| `destinatario_id` | `INT` | `FK, NOT NULL` | Quem receberá a mensagem |
| `conteudo` | `TEXT` | `NOT NULL` | Texto enviado |
| `data_envio` | `TIMESTAMP` | `DEFAULT CURRENT_TIMESTAMP` | Data e hora do envio |
| `lida` | `BOOLEAN` | `DEFAULT FALSE` | Indicador se o destinatário já visualizou |

### 2.8. Tabela `notificacao`
Mapeia a hierarquia de classes abstrata `Notificacao` via padrão *Single Table*.
| Coluna | Tipo | Modificadores | Descrição / Regra |
| :--- | :--- | :--- | :--- |
| `id` | `INT` | `PK, AUTO_INCREMENT` | Identificador da notificação |
| `destinatario_id` | `INT` | `FK, NOT NULL` | Usuário notificado |
| `tipo` | `ENUM` | `NOT NULL` | Subclasse: `'MENSAGEM'`, `'TROCA'` ou `'AVALIACAO'` |
| `mensagem` | `VARCHAR(255)` | `NOT NULL` | Texto amigável gerado pelo polimorfismo |
| `lida` | `BOOLEAN` | `DEFAULT FALSE` | Indicador de leitura |
| `data_envio` | `TIMESTAMP` | `DEFAULT CURRENT_TIMESTAMP` | Horário do evento |
| `referencia_id` | `INT` | `NULL` | ID de origem da entidade relacionada |

---

## 💡 3. Mapeamento POO ↔ Modelo Relacional

1. **Encapsulamento e Integridade**:
   - As validações de domínio executadas nas classes Java (ex: `nota` entre 1 e 5 em `Avaliacao`, e-mail válido com `@` em `Usuario`) são espelhadas diretamente no banco através de restrições `CHECK`, garantindo consistência dupla (camada de aplicação e camada de banco).

2. **Coleções (`ArrayList`) ↔ Tabelas Associativas**:
   - Na classe `Usuario`, os atributos `List<Habilidade> habilidadesOferecidas` e `List<Habilidade> habilidadesDesejadas` são modelados de forma normalizada na tabela `usuario_habilidade` utilizando a coluna discriminadora `tipo`.

3. **Herança e Polimorfismo ↔ Tabela Única (*Single Table Inheritance*)**:
   - A classe abstrata `Notificacao` e suas subclasses concretas (`NotificacaoMensagem`, `NotificacaoTroca`, `NotificacaoAvaliacao`) são armazenadas na tabela `notificacao`. A coluna `tipo` atua como discriminador polimórfico, evitando a complexidade de múltiplos `JOINs` para entidades puramente informativas.

---

## 🚀 4. Como Executar os Scripts

### No MySQL Workbench ou DBeaver:
1. Abra o arquivo [schema.sql](schema.sql) e clique no ícone de raio ⚡ (**Execute**) para criar a base `switchskill_db` e todas as 8 tabelas com suas chaves e índices.
2. Abra o arquivo [seed.sql](seed.sql) e execute-o para popular a base com os dados dos testes do projeto.
3. Abra o arquivo [queries.sql](queries.sql) para executar as 10 consultas analíticas, incluindo o cálculo de match e reputação.

### Via Linha de Comando (MySQL CLI):
```bash
mysql -u root -p < database/schema.sql
mysql -u root -p < database/seed.sql
mysql -u root -p < database/queries.sql
```


## 5. Observações para a integração Java

- O `AUTO_INCREMENT` da tabela `usuario` começa em `1001`, seguindo a convenção atual da classe `Usuario`.
- O banco é responsável por gerar os identificadores durante a persistência. Na integração JDBC/JPA, o backend deverá recuperar o ID gerado pelo MySQL em vez de manter um contador independente em memória.
- Os scripts `seed.sql` usam senhas fictícias simples apenas para demonstração. Em uma aplicação real, armazene hashes de senha, nunca senhas em texto puro.
- A estrutura SQL não conecta automaticamente os repositórios Java atuais ao banco. Ainda será necessário implementar a camada de persistência e mapear as entidades.

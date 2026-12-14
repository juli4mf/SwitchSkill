-- =============================================================================
-- SwitchSkill / SkillSwap - Script DDL de Criação do Banco de Dados Relacional
-- Modelagem alinhada com as classes de domínio POO (Java)
-- Compatível com MySQL 8.0+, MariaDB e adaptável para PostgreSQL/SQLite
-- =============================================================================

CREATE DATABASE IF NOT EXISTS switchskill_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE switchskill_db;

-- Desativa temporariamente a checagem de chaves estrangeiras para permitir recriação limpa
SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS notificacao;
DROP TABLE IF EXISTS mensagem;
DROP TABLE IF EXISTS avaliacao;
DROP TABLE IF EXISTS troca;
DROP TABLE IF EXISTS solicitacao_troca;
DROP TABLE IF EXISTS usuario_habilidade;
DROP TABLE IF EXISTS habilidade;
DROP TABLE IF EXISTS usuario;
SET FOREIGN_KEY_CHECKS = 1;

-- -----------------------------------------------------------------------------
-- 1. TABELA: usuario
-- Mapeia a classe: switchskillbackend.model.Usuario
-- Armazena os perfis dos participantes com controle de unicidade de email
-- -----------------------------------------------------------------------------
CREATE TABLE usuario (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nome VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    senha VARCHAR(255) NOT NULL,
    descricao TEXT,
    data_cadastro TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_usuario_nome CHECK (CHAR_LENGTH(TRIM(nome)) > 0),
    CONSTRAINT chk_usuario_email CHECK (email LIKE '%@%.%')
) ENGINE=InnoDB AUTO_INCREMENT=1001;

-- -----------------------------------------------------------------------------
-- 2. TABELA: habilidade
-- Mapeia a classe: switchskillbackend.model.Habilidade
-- Catálogo de conhecimentos com categoria (ex: Programação, Arte) e nível (Básico, etc.)
-- -----------------------------------------------------------------------------
CREATE TABLE habilidade (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nome VARCHAR(100) NOT NULL,
    categoria VARCHAR(80) NOT NULL,
    nivel VARCHAR(50) NOT NULL,
    CONSTRAINT uk_habilidade_nome_categoria UNIQUE (nome, categoria),
    CONSTRAINT chk_habilidade_nome CHECK (CHAR_LENGTH(TRIM(nome)) > 0),
    CONSTRAINT chk_habilidade_categoria CHECK (CHAR_LENGTH(TRIM(categoria)) > 0),
    CONSTRAINT chk_habilidade_nivel CHECK (CHAR_LENGTH(TRIM(nivel)) > 0)
) ENGINE=InnoDB;

-- -----------------------------------------------------------------------------
-- 3. TABELA ASSOCIATIVA: usuario_habilidade
-- Mapeia os atributos:
--   - List<Habilidade> habilidadesOferecidas ('OFERECE')
--   - List<Habilidade> habilidadesDesejadas ('DESEJA_APRENDER')
-- Resolve o relacionamento N:N entre Usuário e Habilidade
-- -----------------------------------------------------------------------------
CREATE TABLE usuario_habilidade (
    id INT AUTO_INCREMENT PRIMARY KEY,
    usuario_id INT NOT NULL,
    habilidade_id INT NOT NULL,
    tipo ENUM('OFERECE', 'DESEJA_APRENDER') NOT NULL,
    CONSTRAINT fk_uh_usuario FOREIGN KEY (usuario_id) REFERENCES usuario(id) ON DELETE CASCADE,
    CONSTRAINT fk_uh_habilidade FOREIGN KEY (habilidade_id) REFERENCES habilidade(id) ON DELETE CASCADE,
    CONSTRAINT uk_usuario_habilidade_tipo UNIQUE (usuario_id, habilidade_id, tipo)
) ENGINE=InnoDB;

-- -----------------------------------------------------------------------------
-- 4. TABELA: solicitacao_troca
-- Mapeia a classe: switchskillbackend.model.SolicitacaoTroca
-- Propostas de troca enviadas de um usuário para outro
-- -----------------------------------------------------------------------------
CREATE TABLE solicitacao_troca (
    id INT AUTO_INCREMENT PRIMARY KEY,
    solicitante_id INT NOT NULL,
    destinatario_id INT NOT NULL,
    habilidade_oferecida_id INT NOT NULL,
    habilidade_desejada_id INT NOT NULL,
    status ENUM('PENDENTE', 'ACEITA', 'RECUSADA') NOT NULL DEFAULT 'PENDENTE',
    data_solicitacao TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    solicitacao_ativa TINYINT GENERATED ALWAYS AS (
        CASE WHEN status <> 'RECUSADA' THEN 1 ELSE NULL END
    ) STORED,
    CONSTRAINT fk_sol_solicitante FOREIGN KEY (solicitante_id) REFERENCES usuario(id) ON DELETE CASCADE,
    CONSTRAINT fk_sol_destinatario FOREIGN KEY (destinatario_id) REFERENCES usuario(id) ON DELETE CASCADE,
    CONSTRAINT fk_sol_hab_oferecida FOREIGN KEY (habilidade_oferecida_id) REFERENCES habilidade(id),
    CONSTRAINT fk_sol_hab_desejada FOREIGN KEY (habilidade_desejada_id) REFERENCES habilidade(id),
    CONSTRAINT chk_solicitacao_usuarios_distintos CHECK (solicitante_id <> destinatario_id),
    CONSTRAINT uk_solicitacao_ativa UNIQUE (
        solicitante_id, destinatario_id,
        habilidade_oferecida_id, habilidade_desejada_id,
        solicitacao_ativa
    )
) ENGINE=InnoDB;

-- -----------------------------------------------------------------------------
-- 5. TABELA: troca
-- Mapeia a classe: switchskillbackend.model.Troca
-- Efetivação da troca de conhecimento quando a solicitação é aceita
-- -----------------------------------------------------------------------------
CREATE TABLE troca (
    id INT AUTO_INCREMENT PRIMARY KEY,
    solicitacao_id INT NOT NULL UNIQUE, -- Uma solicitação só gera uma única troca
    status ENUM('EM_ANDAMENTO', 'CONCLUIDA', 'CANCELADA') NOT NULL DEFAULT 'EM_ANDAMENTO',
    data_inicio TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    data_conclusao TIMESTAMP NULL,
    CONSTRAINT fk_troca_solicitacao FOREIGN KEY (solicitacao_id) REFERENCES solicitacao_troca(id) ON DELETE RESTRICT
) ENGINE=InnoDB;

-- -----------------------------------------------------------------------------
-- 6. TABELA: avaliacao
-- Mapeia a classe: switchskillbackend.model.Avaliacao
-- Registrada após a conclusão da troca (nota de 1.0 a 5.0)
-- -----------------------------------------------------------------------------
CREATE TABLE avaliacao (
    id INT AUTO_INCREMENT PRIMARY KEY,
    troca_id INT NOT NULL,
    avaliador_id INT NOT NULL,
    avaliado_id INT NOT NULL,
    nota DECIMAL(3, 1) NOT NULL, -- Suporta double (ex: 4.5, 5.0)
    comentario TEXT,
    data_avaliacao TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_av_troca FOREIGN KEY (troca_id) REFERENCES troca(id) ON DELETE CASCADE,
    CONSTRAINT fk_av_avaliador FOREIGN KEY (avaliador_id) REFERENCES usuario(id) ON DELETE CASCADE,
    CONSTRAINT fk_av_avaliado FOREIGN KEY (avaliado_id) REFERENCES usuario(id) ON DELETE CASCADE,
    CONSTRAINT uk_avaliacao_troca_avaliador UNIQUE (troca_id, avaliador_id),
    CONSTRAINT chk_avaliacao_usuarios_distintos CHECK (avaliador_id <> avaliado_id),
    CONSTRAINT chk_avaliacao_nota_faixa CHECK (nota >= 1.0 AND nota <= 5.0)
) ENGINE=InnoDB;

-- -----------------------------------------------------------------------------
-- 7. TABELA: mensagem
-- Mapeia a classe: switchskillbackend.model.Mensagem
-- Mensagens trocadas entre usuários com controle de leitura
-- -----------------------------------------------------------------------------
CREATE TABLE mensagem (
    id INT AUTO_INCREMENT PRIMARY KEY,
    remetente_id INT NOT NULL,
    destinatario_id INT NOT NULL,
    conteudo TEXT NOT NULL,
    data_envio TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    lida BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_msg_remetente FOREIGN KEY (remetente_id) REFERENCES usuario(id) ON DELETE CASCADE,
    CONSTRAINT fk_msg_destinatario FOREIGN KEY (destinatario_id) REFERENCES usuario(id) ON DELETE CASCADE,
    CONSTRAINT chk_mensagem_usuarios_distintos CHECK (remetente_id <> destinatario_id)
) ENGINE=InnoDB;

-- -----------------------------------------------------------------------------
-- 8. TABELA: notificacao
-- Mapeia a hierarquia polimórfica: switchskillbackend.model.Notificacao
-- Subclasses: NotificacaoMensagem, NotificacaoTroca, NotificacaoAvaliacao
-- Implementação do padrão Single Table com coluna discriminadora 'tipo'
-- -----------------------------------------------------------------------------
CREATE TABLE notificacao (
    id INT AUTO_INCREMENT PRIMARY KEY,
    destinatario_id INT NOT NULL,
    tipo ENUM('MENSAGEM', 'TROCA', 'AVALIACAO') NOT NULL,
    mensagem VARCHAR(255) NOT NULL,
    lida BOOLEAN NOT NULL DEFAULT FALSE,
    data_envio TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    referencia_id INT NULL, -- ID opcional da mensagem, troca ou avaliação de origem
    CONSTRAINT fk_notif_destinatario FOREIGN KEY (destinatario_id) REFERENCES usuario(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- -----------------------------------------------------------------------------
-- 9. ÍNDICES DE PERFORMANCE (Otimização de Consultas Analíticas e Joins)
-- -----------------------------------------------------------------------------
CREATE INDEX idx_uh_usuario_tipo ON usuario_habilidade(usuario_id, tipo);
CREATE INDEX idx_uh_habilidade_tipo ON usuario_habilidade(habilidade_id, tipo);
CREATE INDEX idx_solicitacao_status ON solicitacao_troca(status);
CREATE INDEX idx_solicitacao_participantes ON solicitacao_troca(solicitante_id, destinatario_id);
CREATE INDEX idx_troca_status ON troca(status);
CREATE INDEX idx_avaliacao_avaliado ON avaliacao(avaliado_id);
CREATE INDEX idx_mensagem_chat ON mensagem(remetente_id, destinatario_id, data_envio);
CREATE INDEX idx_notificacao_destinatario_lida ON notificacao(destinatario_id, lida);


-- -----------------------------------------------------------------------------
-- 10. TRIGGERS: proteção de regras que dependem de outras tabelas
-- -----------------------------------------------------------------------------
DELIMITER $$

-- Uma troca só pode ser criada a partir de uma solicitação aceita.
CREATE TRIGGER trg_troca_solicitacao_aceita_insert
BEFORE INSERT ON troca
FOR EACH ROW
BEGIN
    DECLARE v_status VARCHAR(20);

    SELECT status
      INTO v_status
      FROM solicitacao_troca
     WHERE id = NEW.solicitacao_id;

    IF v_status IS NULL OR v_status <> 'ACEITA' THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'A troca só pode ser criada após a aceitação da solicitação.';
    END IF;
END$$

-- Também protege alterações posteriores no vínculo da troca.
CREATE TRIGGER trg_troca_solicitacao_aceita_update
BEFORE UPDATE ON troca
FOR EACH ROW
BEGIN
    DECLARE v_status VARCHAR(20);

    SELECT status
      INTO v_status
      FROM solicitacao_troca
     WHERE id = NEW.solicitacao_id;

    IF v_status IS NULL OR v_status <> 'ACEITA' THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'A troca deve estar vinculada a uma solicitação aceita.';
    END IF;
END$$

-- Não permite desfazer o aceite de uma solicitação que já originou uma troca.
CREATE TRIGGER trg_solicitacao_preserva_aceite
BEFORE UPDATE ON solicitacao_troca
FOR EACH ROW
BEGIN
    IF OLD.status = 'ACEITA' AND NEW.status <> 'ACEITA'
       AND EXISTS (
           SELECT 1 FROM troca WHERE solicitacao_id = OLD.id
       ) THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Não é possível alterar o status: esta solicitação já possui uma troca.';
    END IF;
END$$

-- Avaliação só é válida após a conclusão e entre os dois participantes da troca.
CREATE TRIGGER trg_avaliacao_valida_insert
BEFORE INSERT ON avaliacao
FOR EACH ROW
BEGIN
    DECLARE v_status VARCHAR(20);
    DECLARE v_solicitante INT;
    DECLARE v_destinatario INT;

    SELECT t.status, st.solicitante_id, st.destinatario_id
      INTO v_status, v_solicitante, v_destinatario
      FROM troca t
      INNER JOIN solicitacao_troca st ON st.id = t.solicitacao_id
     WHERE t.id = NEW.troca_id;

    IF v_status IS NULL OR v_status <> 'CONCLUIDA' THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Só é possível avaliar uma troca concluída.';
    END IF;

    IF NOT (
        (NEW.avaliador_id = v_solicitante AND NEW.avaliado_id = v_destinatario)
        OR
        (NEW.avaliador_id = v_destinatario AND NEW.avaliado_id = v_solicitante)
    ) THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'A avaliação deve ser feita entre os participantes da troca.';
    END IF;
END$$

CREATE TRIGGER trg_avaliacao_valida_update
BEFORE UPDATE ON avaliacao
FOR EACH ROW
BEGIN
    DECLARE v_status VARCHAR(20);
    DECLARE v_solicitante INT;
    DECLARE v_destinatario INT;

    SELECT t.status, st.solicitante_id, st.destinatario_id
      INTO v_status, v_solicitante, v_destinatario
      FROM troca t
      INNER JOIN solicitacao_troca st ON st.id = t.solicitacao_id
     WHERE t.id = NEW.troca_id;

    IF v_status IS NULL OR v_status <> 'CONCLUIDA' THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Só é possível avaliar uma troca concluída.';
    END IF;

    IF NOT (
        (NEW.avaliador_id = v_solicitante AND NEW.avaliado_id = v_destinatario)
        OR
        (NEW.avaliador_id = v_destinatario AND NEW.avaliado_id = v_solicitante)
    ) THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'A avaliação deve ser feita entre os participantes da troca.';
    END IF;
END$$

DELIMITER ;

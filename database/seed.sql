-- =============================================================================
-- SwitchSkill / SkillSwap - Script DML de Carga Inicial (Seed Data)
-- Dados fictícios de demonstração; usuários usam IDs a partir de 1001.
-- =============================================================================

USE switchskill_db;

-- -----------------------------------------------------------------------------
-- 1. Inserção de Usuários
-- -----------------------------------------------------------------------------
INSERT INTO usuario (id, nome, email, senha, descricao, data_cadastro) VALUES
(1001, 'Ana', 'ana@email.com', '123456', 'Estudante de programação apaixonada por desenvolvimento backend em Java e arquitetura limpa.', '2026-11-20 09:00:00'),
(1002, 'Carlos', 'carlos@email.com', '654321', 'Estudante de design e ilustrador digital. Busco aprender lógica e programação para criar interfaces funcionais.', '2026-11-20 09:15:00'),
(1003, 'Lucas', 'lucas@email.com', '123456', 'Professor de idiomas fluente em Inglês e Espanhol nativo. Apaixonado por compartilhar metodologias de conversação.', '2026-11-21 10:30:00'),
(1004, 'Mariana', 'mariana@email.com', '123456', 'Especialista em Marketing Digital, Copywriting e tráfego orgânico. Quero aprender idiomas e fotografia.', '2026-11-22 14:00:00');

-- -----------------------------------------------------------------------------
-- 2. Inserção de Habilidades
-- -----------------------------------------------------------------------------
INSERT INTO habilidade (id, nome, categoria, nivel) VALUES
(1, 'Java', 'Programação', 'Intermediário'),
(2, 'Design', 'Arte', 'Básico'),
(3, 'Python', 'Programação', 'Avançado'),
(4, 'Espanhol', 'Idiomas', 'Avançado'),
(5, 'Inglês', 'Idiomas', 'Avançado'),
(6, 'Marketing Digital', 'Negócios', 'Intermediário'),
(7, 'Edição de Vídeo', 'Audiovisual', 'Intermediário');

-- -----------------------------------------------------------------------------
-- 3. Associação Usuário <-> Habilidades (Oferecidas e Desejadas)
-- -----------------------------------------------------------------------------
INSERT INTO usuario_habilidade (id, usuario_id, habilidade_id, tipo) VALUES
-- Ana oferece Java e deseja Design (Match com Carlos)
(1, 1001, 1, 'OFERECE'),
(2, 1001, 2, 'DESEJA_APRENDER'),

-- Carlos oferece Design e deseja Java (Match com Ana)
(3, 1002, 2, 'OFERECE'),
(4, 1002, 1, 'DESEJA_APRENDER'),

-- Lucas oferece Espanhol e Inglês, e deseja Java
(5, 1003, 4, 'OFERECE'),
(6, 1003, 5, 'OFERECE'),
(7, 1003, 1, 'DESEJA_APRENDER'),

-- Mariana oferece Marketing Digital e deseja Espanhol (Match com Lucas)
(8, 1004, 6, 'OFERECE'),
(9, 1004, 4, 'DESEJA_APRENDER');

-- -----------------------------------------------------------------------------
-- 4. Solicitações de Troca
-- -----------------------------------------------------------------------------
INSERT INTO solicitacao_troca (id, solicitante_id, destinatario_id, habilidade_oferecida_id, habilidade_desejada_id, status, data_solicitacao) VALUES
-- Proposta 1: Ana solicita a Carlos (Java por Design) -> ACEITA
(1, 1001, 1002, 1, 2, 'ACEITA', '2026-11-23 10:00:00'),

-- Proposta 2: Lucas solicita a Ana (Inglês por Java) -> PENDENTE
(2, 1003, 1001, 5, 1, 'PENDENTE', '2026-11-23 14:30:00'),

-- Proposta 3: Mariana solicita a Lucas (Marketing por Espanhol) -> RECUSADA
(3, 1004, 1003, 6, 4, 'RECUSADA', '2026-11-22 16:45:00');

-- -----------------------------------------------------------------------------
-- 5. Trocas Efetivadas
-- -----------------------------------------------------------------------------
INSERT INTO troca (id, solicitacao_id, status, data_inicio, data_conclusao) VALUES
-- Troca originada da solicitação 1, já concluída com sucesso
(1, 1, 'CONCLUIDA', '2026-11-23 10:05:00', '2026-11-23 18:00:00');

-- -----------------------------------------------------------------------------
-- 6. Avaliações (Registradas após a conclusão da troca)
-- -----------------------------------------------------------------------------
INSERT INTO avaliacao (id, troca_id, avaliador_id, avaliado_id, nota, comentario, data_avaliacao) VALUES
-- Ana avaliou Carlos com nota máxima (exatamente como no Main.java)
(1, 1, 1001, 1002, 5.0, 'Ótima experiência! Aprendi fundamentos essenciais de composição e design visual.', '2026-11-23 18:15:00'),

-- Carlos avaliou Ana com nota máxima
(2, 1, 1002, 1001, 5.0, 'Excelente mentoria de Java! Muito paciente e explicou orientação a objetos perfeitamente.', '2026-11-23 18:30:00');

-- -----------------------------------------------------------------------------
-- 7. Mensagens no Chat
-- -----------------------------------------------------------------------------
INSERT INTO mensagem (id, remetente_id, destinatario_id, conteudo, data_envio, lida) VALUES
(1, 1001, 1002, 'Olá Carlos! Vi que aceitou a solicitação de troca de Java por Design. Como podemos organizar as sessões?', '2026-11-23 10:10:00', TRUE),
(2, 1002, 1001, 'Oi Ana! Que maravilha! Podemos marcar terças e quintas às 19h pelo Google Meet.', '2026-11-23 10:20:00', TRUE),
(3, 1001, 1002, 'Olá! Obrigada pela troca.', '2026-11-23 18:05:00', TRUE),
(4, 1003, 1001, 'Olá Ana! Enviei uma solicitação para aprender Java com você e ensinar Inglês para conversação.', '2026-11-23 14:35:00', FALSE);

-- -----------------------------------------------------------------------------
-- 8. Notificações Polimórficas (Mapeadas por 'tipo')
-- -----------------------------------------------------------------------------
INSERT INTO notificacao (id, destinatario_id, tipo, mensagem, lida, data_envio, referencia_id) VALUES
-- Notificações de Carlos (como no Main.java)
(1, 1002, 'MENSAGEM', 'Você recebeu uma Mensagem!', TRUE, '2026-11-23 10:10:00', 1),
(2, 1002, 'AVALIACAO', 'Você recebeu uma nova avaliação!', TRUE, '2026-11-23 18:15:00', 1),

-- Notificações de Ana
(3, 1001, 'TROCA', 'Você recebeu uma nova solicitação de troca!', TRUE, '2026-11-23 14:30:00', 2),
(4, 1001, 'MENSAGEM', 'Você recebeu uma Mensagem!', FALSE, '2026-11-23 14:35:00', 4),
(5, 1001, 'AVALIACAO', 'Você recebeu uma nova avaliação!', FALSE, '2026-11-23 18:30:00', 2);

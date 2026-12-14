-- =============================================================================
-- SwitchSkill / SkillSwap - Consultas SQL de Validação e Análise (DQL)
-- Testes das regras de negócio, compatibilidade mútua e relatórios
-- =============================================================================

USE switchskill_db;

-- -----------------------------------------------------------------------------
-- 1. Listar todos os usuários cadastrados e data de registro formatada
-- -----------------------------------------------------------------------------
SELECT 
    id,
    nome,
    email,
    descricao,
    DATE_FORMAT(data_cadastro, '%d/%m/%Y %H:%i') AS cadastrado_em
FROM usuario
ORDER BY id ASC;

-- -----------------------------------------------------------------------------
-- 2. Listar todas as habilidades que um usuário específico (ex: Ana, ID = 1001) OFERECE
-- -----------------------------------------------------------------------------
SELECT 
    u.nome AS usuario,
    h.id AS habilidade_id,
    h.nome AS habilidade,
    h.categoria,
    h.nivel
FROM usuario_habilidade uh
INNER JOIN usuario u ON uh.usuario_id = u.id
INNER JOIN habilidade h ON uh.habilidade_id = h.id
WHERE uh.usuario_id = 1001 
  AND uh.tipo = 'OFERECE';

-- -----------------------------------------------------------------------------
-- 3. Listar todas as habilidades que um usuário específico (ex: Ana, ID = 1001) DESEJA APRENDER
-- -----------------------------------------------------------------------------
SELECT 
    u.nome AS usuario,
    h.id AS habilidade_id,
    h.nome AS habilidade,
    h.categoria,
    h.nivel
FROM usuario_habilidade uh
INNER JOIN usuario u ON uh.usuario_id = u.id
INNER JOIN habilidade h ON uh.habilidade_id = h.id
WHERE uh.usuario_id = 1001 
  AND uh.tipo = 'DESEJA_APRENDER';

-- -----------------------------------------------------------------------------
-- 4. ALGORITMO DE RECOMENDAÇÃO: Match Perfeito Bidirecional (Troca Mútua)
-- Encontra parceiros ideais onde:
--   - O Usuário A oferece o que o Usuário B deseja aprender
--   - E o Usuário B oferece o que o Usuário A deseja aprender
-- (Exemplo executado para a usuária Ana, ID = 1001)
-- -----------------------------------------------------------------------------
SELECT 
    u_outro.id AS parceiro_id,
    u_outro.nome AS parceiro_nome,
    u_outro.email AS parceiro_email,
    h_eu_ensino.nome AS o_que_eu_posso_ensinar,
    h_ele_ensina.nome AS o_que_ele_pode_me_ensinar
FROM usuario u_outro
-- Condição 1: O outro deseja aprender algo que eu ofereço
INNER JOIN usuario_habilidade uh_outro_deseja 
    ON uh_outro_deseja.usuario_id = u_outro.id 
   AND uh_outro_deseja.tipo = 'DESEJA_APRENDER'
INNER JOIN usuario_habilidade uh_eu_ofereco 
    ON uh_eu_ofereco.habilidade_id = uh_outro_deseja.habilidade_id 
   AND uh_eu_ofereco.usuario_id = 1001 
   AND uh_eu_ofereco.tipo = 'OFERECE'
INNER JOIN habilidade h_eu_ensino 
    ON h_eu_ensino.id = uh_eu_ofereco.habilidade_id

-- Condição 2: O outro oferece algo que eu desejo aprender
INNER JOIN usuario_habilidade uh_outro_oferece 
    ON uh_outro_oferece.usuario_id = u_outro.id 
   AND uh_outro_oferece.tipo = 'OFERECE'
INNER JOIN usuario_habilidade uh_eu_desejo 
    ON uh_eu_desejo.habilidade_id = uh_outro_oferece.habilidade_id 
   AND uh_eu_desejo.usuario_id = 1001 
   AND uh_eu_desejo.tipo = 'DESEJA_APRENDER'
INNER JOIN habilidade h_ele_ensina 
    ON h_ele_ensina.id = uh_outro_oferece.habilidade_id

WHERE u_outro.id <> 1001;

-- -----------------------------------------------------------------------------
-- 5. Listar solicitações recebidas por um usuário com status e detalhes
-- -----------------------------------------------------------------------------
SELECT 
    st.id AS solicitacao_id,
    u_solic.nome AS solicitante,
    h_oferecida.nome AS oferece,
    h_desejada.nome AS em_troca_de,
    st.status,
    DATE_FORMAT(st.data_solicitacao, '%d/%m/%Y %H:%i') AS data_solicitacao
FROM solicitacao_troca st
INNER JOIN usuario u_solic ON st.solicitante_id = u_solic.id
INNER JOIN habilidade h_oferecida ON st.habilidade_oferecida_id = h_oferecida.id
INNER JOIN habilidade h_desejada ON st.habilidade_desejada_id = h_desejada.id
WHERE st.destinatario_id = 1001
ORDER BY st.data_solicitacao DESC;

-- -----------------------------------------------------------------------------
-- 6. Histórico completo de Trocas (Em Andamento ou Concluídas) com detalhes
-- -----------------------------------------------------------------------------
SELECT 
    t.id AS troca_id,
    u_solic.nome AS participante_1,
    h_solic.nome AS ensina_habilidade_1,
    u_dest.nome AS participante_2,
    h_dest.nome AS ensina_habilidade_2,
    t.status AS status_troca,
    DATE_FORMAT(t.data_inicio, '%d/%m/%Y') AS data_inicio,
    DATE_FORMAT(t.data_conclusao, '%d/%m/%Y') AS data_conclusao
FROM troca t
INNER JOIN solicitacao_troca st ON t.solicitacao_id = st.id
INNER JOIN usuario u_solic ON st.solicitante_id = u_solic.id
INNER JOIN usuario u_dest ON st.destinatario_id = u_dest.id
INNER JOIN habilidade h_solic ON st.habilidade_oferecida_id = h_solic.id
INNER JOIN habilidade h_dest ON st.habilidade_desejada_id = h_dest.id
ORDER BY t.id ASC;

-- -----------------------------------------------------------------------------
-- 7. Reputação dos Usuários: Média de Notas e Total de Avaliações Recebidas
-- -----------------------------------------------------------------------------
SELECT 
    u.id AS usuario_id,
    u.nome AS usuario,
    COUNT(a.id) AS total_avaliacoes,
    COALESCE(ROUND(AVG(a.nota), 1), 0.0) AS reputacao_media
FROM usuario u
LEFT JOIN avaliacao a ON u.id = a.avaliado_id
GROUP BY u.id, u.nome
ORDER BY reputacao_media DESC, total_avaliacoes DESC;

-- -----------------------------------------------------------------------------
-- 8. Histórico de Mensagens no Chat entre dois usuários (ex: Ana e Carlos)
-- -----------------------------------------------------------------------------
SELECT 
    m.id AS mensagem_id,
    u_rem.nome AS remetente,
    u_dest.nome AS destinatario,
    m.conteudo,
    DATE_FORMAT(m.data_envio, '%d/%m/%Y %H:%i') AS enviado_em,
    CASE WHEN m.lida THEN 'Sim' ELSE 'Não' END AS lida
FROM mensagem m
INNER JOIN usuario u_rem ON m.remetente_id = u_rem.id
INNER JOIN usuario u_dest ON m.destinatario_id = u_dest.id
WHERE (m.remetente_id = 1001 AND m.destinatario_id = 1002)
   OR (m.remetente_id = 1002 AND m.destinatario_id = 1001)
ORDER BY m.data_envio ASC;

-- -----------------------------------------------------------------------------
-- 9. Central de Notificações de um Usuário (ex: Ana, ID = 1001)
-- -----------------------------------------------------------------------------
SELECT 
    n.id,
    n.tipo,
    n.mensagem,
    CASE WHEN n.lida THEN 'Lida' ELSE 'Pendente' END AS status_leitura,
    DATE_FORMAT(n.data_envio, '%d/%m/%Y %H:%i') AS recebida_em
FROM notificacao n
WHERE n.destinatario_id = 1001
ORDER BY n.lida ASC, n.data_envio DESC;

-- -----------------------------------------------------------------------------
-- 10. Dashboard Estatístico Geral da Plataforma
-- -----------------------------------------------------------------------------
SELECT 
    (SELECT COUNT(*) FROM usuario) AS total_usuarios,
    (SELECT COUNT(*) FROM habilidade) AS total_habilidades,
    (SELECT COUNT(*) FROM solicitacao_troca) AS total_solicitacoes,
    (SELECT COUNT(*) FROM troca WHERE status = 'EM_ANDAMENTO') AS trocas_em_andamento,
    (SELECT COUNT(*) FROM troca WHERE status = 'CONCLUIDA') AS trocas_concluidas,
    (SELECT COUNT(*) FROM avaliacao) AS total_avaliacoes;

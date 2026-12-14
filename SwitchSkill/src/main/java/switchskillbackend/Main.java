package switchskillbackend;

import java.sql.Connection;
import java.util.List;
import switchskillbackend.exception.*;
import switchskillbackend.model.*;
import switchskillbackend.repository.*;
import switchskillbackend.service.*;

public class Main {

    public static void main(String[] args) {

        // 1. Criando os repositórios
        UsuarioRepository usuarioRepository = new UsuarioRepository();
        HabilidadeRepository habilidadeRepository = new HabilidadeRepository();
        TrocaRepository trocaRepository = new TrocaRepository();
        AvaliacaoRepository avaliacaoRepository = new AvaliacaoRepository();
        MensagemRepository mensagemRepository = new MensagemRepository();
        NotificacaoRepository notificacaoRepository = new NotificacaoRepository();

        // 2. Criando os serviços
        UsuarioService usuarioService = new UsuarioService(usuarioRepository);
        HabilidadeService habilidadeService = new HabilidadeService(habilidadeRepository);
        TrocaService trocaService = new TrocaService(trocaRepository);
        RecomendacaoService recomendacaoService = new RecomendacaoService(usuarioRepository);
        AvaliacaoService avaliacaoService = new AvaliacaoService(avaliacaoRepository);
        MensagemService mensagemService = new MensagemService(mensagemRepository);
        NotificacaoService notificacaoService = new NotificacaoService(notificacaoRepository);

        try {

            Connection conexao = Conexao.conectar();

            if (conexao != null) {
                System.out.println("Banco conectado com sucesso!");
            }
            // 3. Cadastrando usuários
            Usuario ana = new Usuario(
                    "Ana", "ana@email.com", "123456",
                    "Estudante de programação"
            );

            Usuario carlos = new Usuario(
                    "Carlos", "carlos@email.com", "654321",
                    "Estudante de design"
            );

            usuarioService.cadastrarUsuario(ana);
            usuarioService.cadastrarUsuario(carlos);

            System.out.println("=== USUÁRIOS ===");
            for (Usuario usuario : usuarioService.listarUsuarios()) {
                System.out.println(usuario.getNome());
            }

            // 4. Login
            System.out.println("\n=== LOGIN ===");
            Usuario usuarioLogado = usuarioService.login(
                    "ana@email.com", "123456"
            );
            System.out.println("Login realizado: " + usuarioLogado.getNome());

            // 5. Cadastrando habilidades
            Habilidade programacao = new Habilidade(
                    1, "Java", "Programação", "Intermediário"
            );
            Habilidade design = new Habilidade(
                    2, "Design", "Arte", "Básico"
            );

            habilidadeService.cadastrarHabilidade(programacao);
            habilidadeService.cadastrarHabilidade(design);

            ana.adicionarHabilidadeOferecida(programacao);
            ana.adicionarHabilidadeDesejada(design);
            carlos.adicionarHabilidadeOferecida(design);
            carlos.adicionarHabilidadeDesejada(programacao);

            System.out.println("\n=== HABILIDADES ===");
            System.out.println("Ana oferece: " + programacao.getNome());
            System.out.println("Ana deseja: " + design.getNome());

            // 6. Recomendações
            System.out.println("\n=== RECOMENDAÇÕES ===");
            for (Usuario parceiro : recomendacaoService.recomendarParceiros(ana)) {
                System.out.println("Parceiro recomendado: " + parceiro.getNome());
            }

            // 7. Pesquisa por habilidade
            System.out.println("\n=== PESQUISA POR HABILIDADE ===");
            for (Usuario usuario : recomendacaoService.pesquisarUsuariosPorHabilidade(programacao)) {
                System.out.println("Usuário encontrado: " + usuario.getNome());
            }

            // 8. Enviando e respondendo solicitação
            System.out.println("\n=== SOLICITAÇÃO ===");
            SolicitacaoTroca solicitacao = new SolicitacaoTroca(
                    1, ana, carlos, programacao, design
            );
            trocaService.enviarSolicitacao(solicitacao);
            System.out.println("Solicitação enviada!");

            trocaService.responderSolicitacao(1, carlos.getId(), "ACEITA");
            System.out.println("Solicitação aceita!");

            // 9. Criando e concluindo troca
            Troca troca = trocaService.criarTroca(1, 1);
            System.out.println("Troca criada!");

            trocaService.atualizarStatusTroca(1, "CONCLUIDA");
            System.out.println("Troca concluída!");

            // 10. Histórico
            System.out.println("\n=== HISTÓRICO DE TROCAS ===");
            for (Troca historico : trocaService.listarHistoricoPorUsuario(ana.getId())) {
                System.out.println("Troca ID: " + historico.getId());
                System.out.println("Status: " + historico.getStatus());
            }

            // 11. Avaliação
            System.out.println("\n=== AVALIAÇÕES ===");
            Avaliacao avaliacao = new Avaliacao(
                    1, ana, carlos, troca, 5,
                    "Ótima experiência!"
            );
            avaliacaoService.cadastrarAvaliacao(avaliacao);

            List<Avaliacao> avaliacoes =
                    avaliacaoService.listarAvaliacoesPorUsuario(carlos.getId());

            for (Avaliacao a : avaliacoes) {
                System.out.println("Nota recebida: " + a.getNota());
                System.out.println("Comentário: " + a.getComentario());
            }

            System.out.println("Reputação de Carlos: "
                    + avaliacaoService.calcularReputacao(carlos.getId()));

            // 12. Mensagens
            System.out.println("\n=== MENSAGENS ===");
            Mensagem mensagem = new Mensagem(
                    1, ana, carlos, "Olá! Obrigada pela troca."
            );
            mensagemService.enviarMensagem(mensagem);

            List<Mensagem> conversa =
                    mensagemService.listarConversa(ana.getId(), carlos.getId());
            for (Mensagem m : conversa) {
                System.out.println(m.getRemetente().getNome() + ": " + m.getConteudo());
            }

            System.out.println("\n=== MENSAGENS NÃO LIDAS ===");
            List<Mensagem> mensagensNaoLidas =
                    mensagemService.listarNaoLidasPorUsuario(carlos.getId());
            for (Mensagem m : mensagensNaoLidas) {
                System.out.println(m.getConteudo());
            }

            mensagemService.marcarComoLida(1);
            System.out.println("Mensagem lida: " + mensagem.isLida());

            // 13. Notificações
            System.out.println("\n=== NOTIFICAÇÕES ===");
            Notificacao notificacaoMensagem = new NotificacaoMensagem(1, carlos);
            Notificacao notificacaoTroca = new NotificacaoTroca(2, ana);
            Notificacao notificacaoAvaliacao = new NotificacaoAvaliacao(3, carlos);

            notificacaoService.cadastrarNotificacao(notificacaoMensagem);
            notificacaoService.cadastrarNotificacao(notificacaoTroca);
            notificacaoService.cadastrarNotificacao(notificacaoAvaliacao);

            System.out.println("\nNotificações de Carlos:");
            List<Notificacao> notificacoes =
                    notificacaoService.listarPorUsuario(carlos.getId());
            for (Notificacao n : notificacoes) {
                System.out.println(n.gerarMensagem());
            }

            System.out.println("\n=== NOTIFICAÇÕES NÃO LIDAS ===");
            List<Notificacao> notificacoesNaoLidas =
                    notificacaoService.listarNaoLidasPorUsuario(carlos.getId());
            for (Notificacao n : notificacoesNaoLidas) {
                System.out.println(n.gerarMensagem());
            }

            notificacaoService.marcarComoLida(1);
            System.out.println("Notificação lida: " + notificacaoMensagem.isLida());

            // 14. Testes de situações inválidas
            testarUsuariosInvalidos(usuarioService);

            System.out.println("\n=== TODOS OS TESTES FINALIZADOS ===");

        } catch (UsuarioInvalidoException
                | HabilidadeInvalidaException
                | SolicitacaoInvalidaException
                | TrocaInvalidaException
                | AvaliacaoInvalidaException
                | MensagemInvalidaException
                | NotificacaoInvalidaException e) {

            System.out.println("Erro inesperado: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // Testa situações inválidas relacionadas aos usuários
    public static void testarUsuariosInvalidos(UsuarioService usuarioService) {

        System.out.println("\n=== TESTES DE SITUAÇÕES INVÁLIDAS ===");

        // Teste 1: nome vazio
        try {
            Usuario usuarioInvalido = new Usuario(
                    "   ", "teste@email.com", "123456", "Descrição"
            );
            usuarioService.cadastrarUsuario(usuarioInvalido);
            System.out.println("FALHA: o sistema aceitou um nome vazio.");
        } catch (UsuarioInvalidoException e) {
            System.out.println("OK - Nome vazio rejeitado: " + e.getMessage());
        }

        // Teste 2: e-mail inválido
        try {
            Usuario usuarioInvalido = new Usuario(
                    "Teste", "email-invalido", "123456", "Descrição"
            );
            usuarioService.cadastrarUsuario(usuarioInvalido);
            System.out.println("FALHA: o sistema aceitou um e-mail inválido.");
        } catch (UsuarioInvalidoException e) {
            System.out.println("OK - E-mail inválido rejeitado: " + e.getMessage());
        }

        // Teste 3: e-mail duplicado
        try {
            Usuario usuarioDuplicado = new Usuario(
                    "Ana Duplicada", "ana@email.com", "999999", "Outra descrição"
            );
            usuarioService.cadastrarUsuario(usuarioDuplicado);
            System.out.println("FALHA: o sistema aceitou um e-mail duplicado.");
        } catch (UsuarioInvalidoException e) {
            System.out.println("OK - E-mail duplicado rejeitado: " + e.getMessage());
        }

        // Teste 4: senha incorreta
        try {
            usuarioService.login("ana@email.com", "senhaErrada");
            System.out.println("FALHA: o sistema aceitou uma senha incorreta.");
        } catch (UsuarioInvalidoException e) {
            System.out.println("OK - Senha incorreta rejeitada: " + e.getMessage());
        }

        // Teste 5: usuário inexistente
        try {
            usuarioService.buscarUsuarioPorId(-1);
            System.out.println("FALHA: o sistema aceitou um ID inválido.");
        } catch (UsuarioInvalidoException e) {
            System.out.println("OK - ID inválido rejeitado: " + e.getMessage());
        }
    }
}

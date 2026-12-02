package simulador;

import java.util.Scanner;
import java.util.function.Consumer;

class MenuInterativo {
    private final Scanner scanner;
    private final Consumer<String> executarComando;
    private final Terminal terminal;
    private boolean encerrar;

    MenuInterativo() {
        terminal = new Terminal(new SistemaArquivos());
        scanner = terminal.getScanner();
        executarComando = terminal::executarComandoDoMenu;
    }
    void executar() {
        while (!encerrar) {
            System.out.println("\n===================================\nMENU PRINCIPAL\n===================================");
            System.out.println(terminal.estadoSessao());
            System.out.println("1 - Login\n2 - Logout\n3 - Sistema de Arquivos\n4 - Entrada e Saída\n5 - Segurança\n6 - Memória\n7 - Processos\n0 - Sair");
            String opcao = perguntar("Escolha:");
            switch (opcao) {
                case "1" -> login();
                case "2" -> enviar("logout");
                case "3" -> submenu("SISTEMA DE ARQUIVOS", new String[]{"Criar Diretório", "Criar Arquivo", "Atualizar Arquivo", "Remover Arquivo", "Remover Diretório", "Renomear", "Ler Arquivo", "Mostrar Árvore", "Listar Diretório", "Status Sistema", "Mudar Diretório", "Mostrar Diretório Atual"}, this::arquivos);
                case "4" -> submenu("ENTRADA / SAÍDA", new String[]{"Listar fila", "Executar FCFS", "Estado RAID", "Falha Disco", "Recuperar RAID"}, this::entradaSaida);
                case "5" -> submenu("SEGURANÇA", new String[]{"Criar Grupo", "Criar Usuário", "Alterar Senha", "Alterar Permissões", "Alterar Proprietário", "Alterar Grupo", "Criptografar", "Descriptografar", "Antivirus"}, this::seguranca);
                case "6" -> submenu("GERENCIAMENTO DE MEMÓRIA", new String[]{"Criar Processo", "Traduzir Endereço", "Executar Passo", "Status da RAM", "Área Reservada", "Compactar Memória", "Encerrar Processo"}, this::memoria);
                case "7" -> submenu("PROCESSOS", new String[]{"Criar Processo", "Executar Escalonador", "Executar Simulação", "Mostrar Processos", "Mostrar Métricas", "Criar Mutex", "Lock Mutex", "Unlock Mutex", "Mostrar Filas"}, this::processos);
                case "0" -> confirmarSaida();
                default -> System.out.println("Escolha inválida.");
            }
        }
    }
    private void login() {
        String usuario = perguntar("Usuário:");
        String senha = perguntar("Senha:");
        enviar("login " + usuario + " " + senha);
    }
    private void submenu(String titulo, String[] opcoes, Consumer<Integer> acao) {
        boolean voltar = false;
        while (!voltar && !encerrar) {
            System.out.println("\n==============================\n" + titulo + "\n==============================");
            for (int i = 0; i < opcoes.length; i++) System.out.println((i + 1) + " - " + opcoes[i]);
            System.out.println("0 - Voltar");
            String entrada = perguntar("Escolha:");
            try {
                int escolha = Integer.parseInt(entrada);
                if (escolha == 0) voltar = true;
                else if (escolha > 0 && escolha <= opcoes.length) acao.accept(escolha);
                else System.out.println("Escolha inválida.");
            } catch (NumberFormatException erro) { System.out.println("Escolha inválida."); }
        }
    }
    private void arquivos(int opcao) {
        switch (opcao) {
            case 1 -> enviar("mkdir " + perguntar("Caminho do diretório:"));
            case 2 -> enviar("create " + perguntar("Caminho do arquivo:") + " " + perguntar("Tamanho (ex.: 10KB):"));
            case 3 -> enviar("update " + perguntar("Caminho do arquivo:") + " " + perguntar("Novo tamanho:"));
            case 4 -> enviar("rm " + perguntar("Caminho do arquivo:"));
            case 5 -> enviar("rmdir " + perguntar("Caminho do diretório vazio:"));
            case 6 -> enviar("rename " + perguntar("Caminho atual:") + " " + perguntar("Novo nome:"));
            case 7 -> enviar("cat " + perguntar("Caminho do arquivo:"));
            case 8 -> enviar("tree " + perguntar("Caminho (ou /):"));
            case 9 -> enviar("ls " + perguntar("Diretório (ou .):"));
            case 10 -> enviar("fs_status");
            case 11 -> enviar("cd " + perguntar("Diretório:"));
            case 12 -> enviar("pwd");
        }
    }
    private void entradaSaida(int opcao) {
        switch (opcao) {
            case 1 -> enviar("io_queue"); case 2 -> enviar("schedule"); case 3 -> enviar("raid_status");
            case 4 -> enviar("fail_disk " + perguntar("Número do disco (1 ou 2):")); case 5 -> enviar("recover");
        }
    }
    private void seguranca(int opcao) {
        switch (opcao) {
            case 1 -> enviar("groupadd " + perguntar("Nome do grupo:"));
            case 2 -> enviar("useradd " + perguntar("Nome do usuário:") + " " + perguntar("Senha:") + " " + perguntar("Grupo:"));
            case 3 -> alterarSenha();
            case 4 -> enviar("chmod " + perguntar("Caminho:") + " " + perguntar("Permissões octais (ex.: 640):"));
            case 5 -> enviar("chown " + perguntar("Caminho:") + " " + perguntar("Novo proprietário:"));
            case 6 -> enviar("chgrp " + perguntar("Caminho:") + " " + perguntar("Novo grupo:"));
            case 7 -> enviar("encrypt_file " + perguntar("Arquivo:")); case 8 -> enviar("decrypt_file " + perguntar("Arquivo:"));
            case 9 -> enviar("antivirus_scan");
        }
    }
    private void alterarSenha() {
        String usuario = perguntar("Usuário (vazio para a própria conta):");
        String senha = perguntar("Nova senha:");
        enviar(usuario.isBlank() ? "passwd " + senha : "passwd " + usuario + " " + senha);
    }
    private void memoria(int opcao) {
        switch (opcao) {
            case 1 -> {
                String nome = perguntar("Identificador do processo:"); String tamanho = perguntar("Tamanho:");
                System.out.println("1 - Dinâmico\n2 - Reservado"); String tipo = perguntar("Escolha:");
                if (!tipo.equals("1") && !tipo.equals("2")) { System.out.println("Escolha inválida."); return; }
                enviar("create_process " + nome + " " + tamanho + " " + (tipo.equals("2") ? "reserved" : "dynamic"));
            }
            case 2 -> enviar("translate_address " + perguntar("Processo:") + " " + perguntar("Endereço virtual:"));
            case 3 -> enviar("execute_step " + perguntar("Processo:") + " " + perguntar("Endereço virtual (ou 0):"));
            case 4 -> enviar("ram_status"); case 5 -> enviar("memory_status --reserved");
            case 6 -> enviar("memory_compact --reserved"); case 7 -> enviar("terminate_process " + perguntar("Identificador do processo:"));
        }
    }
    private void processos(int opcao) {
        switch (opcao) {
            case 1 -> criarProcessoCPU();
            case 2 -> enviar("schedule " + perguntar("Quantum:") );
            case 3 -> enviar("run " + perguntar("Quantidade de passos (ou vazio para concluir):"));
            case 4 -> enviar("process_list"); case 5 -> enviar("metrics");
            case 6 -> enviar("mutex_create " + perguntar("Nome do mutex:"));
            case 7 -> enviar("mutex_lock " + perguntar("Processo:") + " " + perguntar("Mutex:"));
            case 8 -> enviar("mutex_unlock " + perguntar("Processo:") + " " + perguntar("Mutex:"));
            case 9 -> enviar("process_queues");
        }
    }
    private void criarProcessoCPU() {
        String nome = perguntar("Nome:"); String burst = perguntar("Burst:"); String prioridade = perguntar("Prioridade (menor número é maior prioridade):");
        System.out.println("1 - Normal\n2 - Critical"); String tipo = perguntar("Tipo:");
        if (!tipo.equals("1") && !tipo.equals("2")) { System.out.println("Escolha inválida."); return; }
        System.out.println("1 - Sem syscall\n2 - Programada\n3 - Aleatória"); String temSyscall = perguntar("Possui syscall?:");
        if (!temSyscall.equals("1") && !temSyscall.equals("2") && !temSyscall.equals("3")) { System.out.println("Escolha inválida."); return; }
        String comando = "create_process " + nome + " " + burst + " " + prioridade + " " + (tipo.equals("2") ? "critical" : "normal");
        if (temSyscall.equals("2")) comando += " syscall " + perguntar("Instante:") + " " + perguntar("Duração:");
        else if (temSyscall.equals("3")) comando += " syscall random";
        enviar(comando);
    }
    private void enviar(String comando) { if (!comando.isBlank()) executarComando.accept(comando.trim()); }
    private String perguntar(String texto) {
        System.out.println(texto + "\n>");
        if (!scanner.hasNextLine()) { encerrar = true; return ""; }
        return scanner.nextLine().trim();
    }
    private void confirmarSaida() {
        String resposta = perguntar("Deseja encerrar o simulador? (s/n):");
        if (resposta.equalsIgnoreCase("s") || resposta.equalsIgnoreCase("sim")) encerrar = true;
    }
}

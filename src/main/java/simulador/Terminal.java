package simulador;

import java.util.List;
import java.util.Scanner;
import java.time.format.DateTimeFormatter;

class Terminal {
    private final SistemaArquivos sistema;
    private final GerenciadorArquivos arquivos;
    private final Scanner scanner = new Scanner(System.in);

    Terminal(SistemaArquivos sistema) { this.sistema = sistema; arquivos = sistema.getGerenciador(); }
    void executar() {
        System.out.println("Simulador de Sistema de Arquivos. Digite 'help' para comandos ou 'exit' para sair.");
        while (true) {
            System.out.print(arquivos.pwd() + "> ");
            if (!scanner.hasNextLine()) break;
            String linha = scanner.nextLine().trim();
            if (linha.isEmpty()) continue;
            if (linha.equals("exit") || linha.equals("quit")) break;
            try { executarComando(linha); }
            catch (RuntimeException erro) { System.out.println("Erro: " + erro.getMessage()); }
        }
    }
    private void executarComando(String linha) {
        String[] args = linha.split("\\s+");
        String comando = args[0];
        switch (comando) {
            case "help" -> ajuda();
            case "mkdir" -> { exigir(args, 2); arquivos.mkdir(args[1]); }
            case "create" -> { exigir(args, 3); arquivos.create(args[1], parseTamanho(args[2])); }
            case "ls" -> listar(args.length > 1 ? args[1] : ".");
            case "tree" -> arvore(args.length > 1 ? args[1] : "/");
            case "cd" -> { exigir(args, 2); arquivos.cd(args[1]); }
            case "pwd" -> System.out.println(arquivos.pwd());
            case "rm" -> { exigir(args, 2); arquivos.rm(args[1]); }
            case "rmdir" -> { exigir(args, 2); arquivos.rmdir(args[1]); }
            case "rename" -> { exigir(args, 3); arquivos.rename(args[1], args[2]); }
            case "cat" -> cat(args);
            case "update" -> { exigir(args, 3); arquivos.update(args[1], parseTamanho(args[2])); }
            case "fs_status" -> status();
            case "io_queue" -> mostrarFilaIO();
            case "schedule" -> escalonar();
            case "raid_status" -> statusRaid();
            case "fail_disk" -> {
                exigir(args, 2);
                int numeroDisco = parseInteiro(args[1]);
                sistema.getGerenciadorIO().falharDisco(numeroDisco);
                System.out.println("Disco " + numeroDisco + " marcado como indisponível.");
            }
            case "recover" -> recuperar();
            default -> throw new IllegalArgumentException("Comando desconhecido. Digite 'help'.");
        }
    }
    private void listar(String caminho) {
        for (NoSistema no : arquivos.listar(caminho))
            System.out.println(no.isDiretorio() ? no.getNome() + "/" : no.getNome() + " (" + sistema.formatarTamanho(((Arquivo) no).getINode().getTamanhoBytes()) + ")");
    }
    private void arvore(String caminho) {
        Diretorio raiz = caminho.equals("/") ? arquivos.getRaiz() : diretorio(caminho);
        System.out.println(caminho.equals("/") ? "/" : raiz.getNome());
        imprimirArvore(raiz, "");
    }
    private Diretorio diretorio(String caminho) {
        return arquivos.resolverDiretorio(caminho);
    }
    private void imprimirArvore(Diretorio diretorio, String prefixo) {
        List<NoSistema> filhos = List.copyOf(diretorio.getFilhos());
        for (int i = 0; i < filhos.size(); i++) {
            NoSistema no = filhos.get(i); boolean ultimo = i == filhos.size() - 1;
            String ramo = ultimo ? "└── " : "├── ";
            if (no instanceof Diretorio d) {
                System.out.println(prefixo + ramo + d.getNome());
                imprimirArvore(d, prefixo + (ultimo ? "    " : "│   "));
            } else {
                Arquivo a = (Arquivo) no;
                System.out.println(prefixo + ramo + a.getNome() + " (" + sistema.formatarTamanho(a.getINode().getTamanhoBytes()) + ")");
            }
        }
    }
    private void cat(String[] args) {
        exigir(args, 2); Arquivo arquivo = arquivos.arquivo(args[1]);
        int discoOrigem = sistema.getGerenciadorIO().ler(arquivo);
        System.out.println("Leitura atendida pelo disco " + discoOrigem + ".");
        System.out.println("[Conteúdo simulado de " + arquivo.getNome() + "; tamanho " + sistema.formatarTamanho(arquivo.getINode().getTamanhoBytes()) + "]");
    }
    private void mostrarFilaIO() {
        List<RequisicaoIO> fila = sistema.getGerenciadorIO().getFila();
        if (fila.isEmpty()) { System.out.println("Fila de E/S vazia."); return; }
        DateTimeFormatter formato = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        for (int i = 0; i < fila.size(); i++) {
            RequisicaoIO requisicao = fila.get(i);
            System.out.printf("%d. %s | %s | trilha %d | %s | %s%n", i + 1,
                    requisicao.getTipo(), requisicao.getArquivo().getNome(), requisicao.getTrilha(),
                    sistema.formatarTamanho(requisicao.getTamanho()), formato.format(requisicao.getHorarioCriacao()));
        }
    }
    private void escalonar() {
        GerenciadorIO io = sistema.getGerenciadorIO();
        int inicial = io.getPosicaoCabeca();
        EscalonadorFCFS.Resultado resultado = io.escalonar();
        System.out.println("Posição inicial: " + inicial);
        System.out.println("Fila:");
        for (RequisicaoIO requisicao : resultado.requisicoes()) System.out.println(requisicao.getTrilha());
        StringBuilder percurso = new StringBuilder(String.valueOf(inicial));
        for (RequisicaoIO requisicao : resultado.requisicoes()) percurso.append(" -> ").append(requisicao.getTrilha());
        System.out.println("Atendimento: " + percurso);
        System.out.println("Total de movimento: " + resultado.movimentoTotal() + " trilhas");
    }
    private void statusRaid() {
        GerenciadorIO io = sistema.getGerenciadorIO();
        System.out.println("RAID ativo: RAID 1");
        System.out.println("Quantidade de discos: " + io.getDiscos().size());
        for (DiscoFisico disco : io.getDiscos())
            System.out.printf("Disco %d: %s (%d arquivos espelhados)%n", disco.getNumero(),
                    disco.isDisponivel() ? "DISPONÍVEL" : "INDISPONÍVEL", disco.quantidadeArquivos());
    }
    private void recuperar() {
        int quantidade = sistema.getGerenciadorIO().recuperarDiscos();
        System.out.println("Discos recuperados: " + quantidade);
        System.out.println("Arquivos disponíveis no espelho: " + sistema.getGerenciadorIO().getDiscos().stream()
                .filter(DiscoFisico::isDisponivel).mapToInt(DiscoFisico::quantidadeArquivos).max().orElse(0));
        statusRaid();
    }
    private void status() {
        Disco disco = sistema.getDisco();
        System.out.println("Tamanho do bloco: " + Disco.TAMANHO_BLOCO + " bytes (4 KB)");
        System.out.println("Quantidade total: " + disco.getQuantidade());
        System.out.println("Quantidade livre: " + disco.getQuantidadeLivre());
        System.out.println("Quantidade ocupada: " + disco.getQuantidadeOcupada());
        System.out.println("\nMapa do disco:");
        for (Bloco bloco : sistema.blocos()) {
            String dono = bloco.getProprietario() == null ? (bloco.getNumero() == 0 ? "ROOT" : "LIVRE") : bloco.getProprietario().getNome();
            System.out.printf("%02d %s%n", bloco.getNumero(), dono);
        }
        System.out.println("\nFragmentação interna: " + sistema.getFragmentacaoInterna() + " bytes");
        System.out.println("Fragmentação externa: 0 bytes");
        System.out.println("Necessidade de compactação: NÃO");
        System.out.println("RAID 1 ativo: " + sistema.getGerenciadorIO().getDiscos().size() + " discos físicos simulados");
    }
    private long parseTamanho(String texto) {
        String valor = texto.toUpperCase();
        long multiplicador = 1;
        if (valor.endsWith("KB")) { multiplicador = 1024; valor = valor.substring(0, valor.length() - 2); }
        else if (valor.endsWith("MB")) { multiplicador = 1024L * 1024; valor = valor.substring(0, valor.length() - 2); }
        else if (valor.endsWith("B")) valor = valor.substring(0, valor.length() - 1);
        try { return Math.multiplyExact(Long.parseLong(valor), multiplicador); }
        catch (NumberFormatException | ArithmeticException erro) { throw new IllegalArgumentException("Tamanho inválido: " + texto); }
    }
    private void exigir(String[] args, int quantidade) {
        if (args.length != quantidade) throw new IllegalArgumentException("Quantidade de argumentos inválida. Digite 'help'.");
    }
    private int parseInteiro(String texto) {
        try { return Integer.parseInt(texto); }
        catch (NumberFormatException erro) { throw new IllegalArgumentException("Número de disco inválido: " + texto); }
    }
    private void ajuda() {
        System.out.println("mkdir caminho | create caminho tamanho | ls [caminho] | tree [caminho] | cd caminho | pwd");
        System.out.println("rm arquivo | rmdir diretorio-vazio | rename caminho novo-nome | cat arquivo | update arquivo tamanho | fs_status");
        System.out.println("io_queue | schedule | raid_status | fail_disk 1|2 | recover | exit");
        System.out.println("Tamanhos aceitos: bytes (B), KB ou MB.");
    }
}

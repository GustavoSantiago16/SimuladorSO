package simulador;

import java.util.List;
import java.util.Scanner;
import java.time.format.DateTimeFormatter;

class Terminal {
    private final SistemaArquivos sistema;
    private final GerenciadorArquivos arquivos;
    private final Seguranca seguranca = new Seguranca();
    private final Antivirus antivirus = new Antivirus();
    private final GerenciadorMemoria memoria = new GerenciadorMemoria();
    private final GerenciadorProcessos processos = new GerenciadorProcessos(memoria);
    private final Scanner scanner = new Scanner(System.in);

    Terminal(SistemaArquivos sistema) { this.sistema = sistema; arquivos = sistema.getGerenciador(); }
    Scanner getScanner() { return scanner; }
    String estadoSessao() {
        Usuario usuario = seguranca.getSessao().getUsuario();
        if (usuario == null) return "Usuário: não autenticado";
        return "Usuário: " + usuario.getNome() + "\nModo: " + usuario.getModoExecucao();
    }
    private void executarComando(String linha) {
        String[] args = linha.split("\\s+");
        String comando = args[0];
        switch (comando) {
            case "help" -> ajuda();
            case "login" -> { exigir(args, 3); seguranca.getUsuarios().autenticar(args[1], args[2]); System.out.println("Login efetuado: " + args[1]); }
            case "logout" -> { seguranca.exigirSessao(); seguranca.getSessao().encerrar(); System.out.println("Sessão encerrada."); }
            case "whoami" -> { Usuario u = seguranca.exigirSessao(); System.out.println(u.getNome() + " (" + u.getModoExecucao() + ")"); }
            case "useradd" -> criarUsuario(args);
            case "groupadd" -> criarGrupo(args);
            case "passwd" -> alterarSenha(args);
            case "mkdir" -> criarDiretorio(args);
            case "create" -> criarArquivo(args);
            case "ls" -> listar(args);
            case "tree" -> arvore(args.length > 1 ? args[1] : "/");
            case "cd" -> mudarDiretorio(args);
            case "pwd" -> { seguranca.exigirSessao(); System.out.println(arquivos.pwd()); }
            case "rm" -> remover(args);
            case "rmdir" -> removerDiretorio(args);
            case "rename" -> renomear(args);
            case "cat" -> cat(args);
            case "update" -> atualizar(args);
            case "chmod" -> chmod(args);
            case "chown" -> chown(args);
            case "chgrp" -> chgrp(args);
            case "encrypt_file" -> criptografar(args);
            case "decrypt_file" -> descriptografar(args);
            case "antivirus_scan" -> verificarVirus();
            case "fs_status" -> { seguranca.exigirSessao(); status(); }
            case "io_queue" -> { seguranca.exigirSessao(); mostrarFilaIO(); }
            case "schedule" -> { seguranca.exigirSessao(); if (args.length == 1) escalonar(); else { exigir(args, 2); processos.configurarQuantum(parseInteiro(args[1])); System.out.println("Quantum configurado: " + args[1]); } }
            case "raid_status" -> { seguranca.exigirSessao(); statusRaid(); }
            case "fail_disk" -> { seguranca.exigirRoot(); exigir(args, 2); int n = parseInteiro(args[1]); sistema.getGerenciadorIO().falharDisco(n); System.out.println("Disco " + n + " marcado como indisponível."); }
            case "recover" -> { seguranca.exigirRoot(); recuperar(); }
            case "create_process" -> criarProcesso(args);
            case "terminate_process" -> { seguranca.exigirSessao(); exigir(args, 2); if (processos.possui(args[1])) processos.terminar(args[1]); else memoria.terminarProcesso(args[1]); }
            case "memory_status" -> memoryStatus(args);
            case "memory_compact" -> compactarMemoria(args);
            case "translate_address" -> traduzirEndereco(args);
            case "execute_step" -> executarPasso(args);
            case "ram_status" -> { seguranca.exigirSessao(); exigir(args, 1); memoria.statusRam(); }
            case "run" -> executarProcessos(args);
            case "metrics" -> { seguranca.exigirSessao(); exigir(args, 1); processos.metricas(); }
            case "process_list" -> { seguranca.exigirSessao(); exigir(args, 1); processos.mostrarProcessos(); }
            case "process_queues" -> { seguranca.exigirSessao(); exigir(args, 1); processos.mostrarFilas(); }
            case "mutex_create" -> { seguranca.exigirSessao(); exigir(args, 2); processos.criarMutex(args[1]); }
            case "mutex_lock" -> { seguranca.exigirSessao(); exigir(args, 3); processos.lock(args[1], args[2]); }
            case "mutex_unlock" -> { seguranca.exigirSessao(); exigir(args, 3); processos.unlock(args[1], args[2]); }
            default -> throw new IllegalArgumentException("Comando desconhecido. Digite 'help'.");
        }
    }
    void executarComandoDoMenu(String linha) {
        try { executarComando(linha); }
        catch (RuntimeException erro) { System.out.println("Erro: " + erro.getMessage()); }
        finally { seguranca.finalizarComando(); }
    }
    private void criarUsuario(String[] args) {
        seguranca.exigirRoot(); exigir(args, 4);
        seguranca.getUsuarios().criarUsuario(args[1], args[2], args[3]);
        System.out.println("Usuário criado: " + args[1]);
    }
    private void criarGrupo(String[] args) {
        seguranca.exigirRoot(); exigir(args, 2); seguranca.getUsuarios().criarGrupo(args[1]);
        System.out.println("Grupo criado: " + args[1]);
    }
    private void alterarSenha(String[] args) {
        Usuario atual = seguranca.exigirSessao();
        if (args.length == 2) seguranca.getUsuarios().alterarSenha(atual.getNome(), args[1]);
        else if (args.length == 3) { seguranca.exigirRoot(); seguranca.getUsuarios().alterarSenha(args[1], args[2]); }
        else throw new IllegalArgumentException("Uso: passwd [usuario] nova_senha");
        System.out.println("Senha alterada.");
    }
    private void criarDiretorio(String[] args) {
        exigir(args, 2); Usuario u = seguranca.exigirSessao(); Diretorio pai = arquivos.diretorioPai(args[1]);
        seguranca.exigirPermissao(pai, 3, "mkdir"); arquivos.mkdir(args[1], u);
    }
    private void criarArquivo(String[] args) {
        exigir(args, 3); Usuario u = seguranca.exigirSessao(); Diretorio pai = arquivos.diretorioPai(args[1]);
        seguranca.exigirPermissao(pai, 3, "create"); arquivos.create(args[1], parseTamanho(args[2]), u);
        Arquivo arquivo = arquivos.arquivo(args[1]);
        antivirus.registrar(arquivo);
        System.out.println("Arquivo criado com sucesso: " + arquivo.getNome());
    }
    private void mudarDiretorio(String[] args) {
        exigir(args, 2); seguranca.exigirSessao(); Diretorio d = arquivos.resolverDiretorio(args[1]);
        seguranca.exigirPermissao(d, 1, "cd"); arquivos.cd(args[1]);
    }
    private void remover(String[] args) {
        exigir(args, 2); seguranca.exigirSessao(); Arquivo a = arquivos.arquivo(args[1]);
        seguranca.exigirPermissao(arquivos.diretorioPai(args[1]), 3, "rm"); arquivos.rm(args[1]);
    }
    private void removerDiretorio(String[] args) {
        exigir(args, 2); seguranca.exigirSessao(); seguranca.exigirPermissao(arquivos.diretorioPai(args[1]), 3, "rmdir"); arquivos.rmdir(args[1]);
    }
    private void renomear(String[] args) {
        exigir(args, 3); seguranca.exigirSessao(); seguranca.exigirPermissao(arquivos.diretorioPai(args[1]), 3, "rename"); arquivos.rename(args[1], args[2]);
    }
    private void atualizar(String[] args) {
        exigir(args, 3); seguranca.exigirSessao(); Arquivo a = arquivos.arquivo(args[1]); seguranca.exigirPermissao(a, 2, "update");
        arquivos.update(args[1], parseTamanho(args[2])); antivirus.registrar(a);
    }
    private void chmod(String[] args) {
        exigir(args, 3); Usuario u = seguranca.exigirSessao(); NoSistema no = resolverNo(args[1]);
        if (!seguranca.getSessao().isRoot() && !no.getProprietario().equals(u.getNome())) throw new SecurityException("Somente o proprietário ou root pode alterar permissões.");
        int modo;
        try { modo = Integer.parseInt(args[2], 8); } catch (NumberFormatException erro) { throw new IllegalArgumentException("Use permissões octais, por exemplo 640."); }
        if (modo < 0 || modo > 0777) throw new IllegalArgumentException("Permissões fora do intervalo 000 a 777.");
        arquivos.chmod(args[1], modo);
    }
    private void chown(String[] args) {
        seguranca.exigirRoot(); exigir(args, 3);
        if (!seguranca.getUsuarios().existeUsuario(args[2])) throw new IllegalArgumentException("Usuário não encontrado.");
        arquivos.chown(args[1], args[2]);
    }
    private void chgrp(String[] args) {
        seguranca.exigirRoot(); exigir(args, 3);
        if (seguranca.getUsuarios().grupo(args[2]) == null) throw new IllegalArgumentException("Grupo não encontrado.");
        arquivos.chgrp(args[1], args[2]);
    }
    private void criptografar(String[] args) {
        exigir(args, 2); seguranca.exigirSessao(); Arquivo a = arquivos.arquivo(args[1]); seguranca.exigirPermissao(a, 2, "encrypt_file");
        a.setCriptografado(true); sistema.getGerenciadorIO().escrever(a);
        System.out.println("Arquivo criptografado. Conteúdo no disco: " + sistema.getGerenciadorIO().conteudoArmazenado(a));
    }
    private void descriptografar(String[] args) {
        exigir(args, 2); seguranca.exigirSessao(); Arquivo a = arquivos.arquivo(args[1]); seguranca.exigirPermissao(a, 2, "decrypt_file");
        String texto = sistema.getGerenciadorIO().lerConteudo(a);
        a.setCriptografado(false);
        System.out.println("Conteúdo descriptografado: " + texto);
        System.out.println("O disco mantém a cópia criptografada em repouso.");
    }
    private void verificarVirus() {
        seguranca.exigirSessao(); seguranca.exigirRoot();
        for (Arquivo arquivo : sistema.todosArquivos()) System.out.println((antivirus.verificar(arquivo) ? "OK" : "ALERTA") + " " + caminho(arquivo));
    }
    private void criarProcesso(String[] args) {
        seguranca.exigirSessao();
        if (args.length == 3 || args.length == 4 && (args[3].equalsIgnoreCase("reserved") || args[3].equalsIgnoreCase("dynamic"))) {
            boolean reservado = args.length == 4 && args[3].equalsIgnoreCase("reserved");
            memoria.criarProcesso(args[1], parseTamanho(args[2]), reservado);
            return;
        }
        if (args.length < 5 || args.length > 8) throw new IllegalArgumentException("Uso: create_process nome burst prioridade tipo [syscall instante duração|syscall random]");
        Syscall syscall = null;
        if (args.length > 5) {
            if (!args[5].equalsIgnoreCase("syscall")) throw new IllegalArgumentException("Use syscall para configurar o bloqueio.");
            if (args.length == 7 && args[6].equalsIgnoreCase("random")) syscall = Syscall.aleatoria(parseInteiro(args[2]));
            else if (args.length == 8) syscall = new Syscall(parseInteiro(args[6]), parseInteiro(args[7]));
            else throw new IllegalArgumentException("Uso: create_process nome burst prioridade tipo syscall instante duração ou syscall random");
        }
        processos.criar(args[1], parseInteiro(args[2]), parseInteiro(args[3]), args[4], syscall);
    }
    private void memoryStatus(String[] args) {
        seguranca.exigirSessao();
        if (args.length == 1) memoria.statusMemoria();
        else if (args.length == 2 && args[1].equals("--reserved")) memoria.statusReservado();
        else throw new IllegalArgumentException("Uso: memory_status [--reserved]");
    }
    private void compactarMemoria(String[] args) {
        seguranca.exigirSessao(); exigir(args, 2);
        if (!args[1].equals("--reserved")) throw new IllegalArgumentException("Uso: memory_compact --reserved");
        memoria.compactarReservado();
    }
    private void traduzirEndereco(String[] args) {
        seguranca.exigirSessao(); exigir(args, 3);
        System.out.println(memoria.traduzir(args[1], parseEndereco(args[2])));
    }
    private void executarPasso(String[] args) {
        seguranca.exigirSessao();
        if (args.length < 2 || args.length > 3) throw new IllegalArgumentException("Uso: execute_step pid [endereço_virtual]");
        memoria.executarPasso(args[1], args.length == 3 ? parseEndereco(args[2]) : null);
    }
    private void executarProcessos(String[] args) {
        seguranca.exigirSessao();
        if (args.length == 1) processos.executar(null);
        else { exigir(args, 2); processos.executar(parseInteiro(args[1])); }
    }
    private long parseEndereco(String texto) {
        try { return Long.parseLong(texto); }
        catch (NumberFormatException erro) { throw new IllegalArgumentException("Endereço inválido: " + texto); }
    }
    private NoSistema resolverNo(String caminho) {
        return arquivos.resolverNo(caminho);
    }
    private String caminho(Arquivo arquivo) {
        List<String> partes = new java.util.ArrayList<>();
        for (NoSistema no = arquivo; no != null && no.getPai() != null; no = no.getPai()) partes.add(0, no.getNome());
        return "/" + String.join("/", partes);
    }
    private String modoTexto(int modo) {
        StringBuilder texto = new StringBuilder();
        char[] bits = {'r', 'w', 'x'};
        for (int shift : new int[]{6, 3, 0}) for (int bit : new int[]{4, 2, 1}) texto.append((modo >> shift & bit) != 0 ? bits[bit == 4 ? 0 : bit == 2 ? 1 : 2] : '-');
        return texto.toString();
    }
    private void listar(String[] args) {
        Usuario usuario = seguranca.exigirSessao();
        boolean detalhado = args.length > 1 && args[1].equals("-l");
        String caminho = args.length > 1 && !detalhado ? args[1] : args.length > 2 ? args[2] : ".";
        Diretorio diretorio = arquivos.resolverDiretorio(caminho);
        seguranca.exigirPermissao(diretorio, 4, "ls");
        for (NoSistema no : diretorio.getFilhos()) {
            if (detalhado) {
                String tipo = no.isDiretorio() ? "d" : "-";
                System.out.printf("%s%s %s %s %s%n", tipo, modoTexto(no.getPermissoes()), no.getProprietario(), no.getGrupo(), no.getNome());
            } else System.out.println(no.isDiretorio() ? no.getNome() + "/" : no.getNome() + " (" + sistema.formatarTamanho(((Arquivo) no).getINode().getTamanhoBytes()) + ")");
        }
    }
    private void arvore(String caminho) {
        seguranca.exigirSessao();
        Diretorio raiz = caminho.equals("/") ? arquivos.getRaiz() : diretorio(caminho);
        seguranca.exigirPermissao(raiz, 4, "tree");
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
        exigir(args, 2); seguranca.exigirSessao(); Arquivo arquivo = arquivos.arquivo(args[1]);
        seguranca.exigirPermissao(arquivo, 4, "cat");
        String conteudo = sistema.getGerenciadorIO().lerConteudo(arquivo);
        System.out.println("[Conteúdo simulado de " + arquivo.getNome() + "; tamanho " + sistema.formatarTamanho(arquivo.getINode().getTamanhoBytes()) + "]");
        System.out.println(conteudo);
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
        System.out.println("create_process pid tamanho [reserved|dynamic] | terminate_process pid | memory_status [--reserved] | memory_compact --reserved");
        System.out.println("translate_address pid endereço | execute_step pid [endereço] | ram_status");
        System.out.println("create_process nome burst prioridade tipo [syscall instante duração|syscall random] | schedule quantum | run [passos]");
        System.out.println("process_list | process_queues | metrics | mutex_create nome | mutex_lock pid mutex | mutex_unlock pid mutex");
        System.out.println("Tamanhos aceitos: bytes (B), KB ou MB.");
    }
}

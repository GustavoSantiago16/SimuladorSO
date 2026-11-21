package simulador;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

class GerenciadorMemoria {
    static final int TAMANHO_PAGINA = 4 * 1024;
    private static final long TAMANHO_RESERVADO = 64L * 1024;
    private static final long TAMANHO_KERNEL = 8L * 1024;
    private static final long TAMANHO_RAM_DINAMICA = 32L * 1024;
    private static final long TAMANHO_SWAP = 128L * 1024;
    private final Map<String, ProcessoMemoria> processos = new LinkedHashMap<>();
    private final List<QuadroMemoria> quadros = new ArrayList<>();
    private long relogio;

    GerenciadorMemoria() {
        for (int i = 0; i < TAMANHO_RAM_DINAMICA / TAMANHO_PAGINA; i++) quadros.add(new QuadroMemoria(i));
    }
    void criarProcesso(String id, long tamanho, boolean reservado) {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("Identificador de processo inválido.");
        if (processos.containsKey(id)) throw new IllegalArgumentException("Processo já existe: " + id);
        if (tamanho <= 0) throw new IllegalArgumentException("O tamanho do processo deve ser positivo.");
        if (reservado) {
            long base = encontrarEndereco(tamanho);
            if (base < 0) throw new IllegalStateException("Não há espaço contíguo suficiente na área reservada.");
            processos.put(id, new ProcessoMemoria(id, tamanho, true, base));
            System.out.printf("Processo %s criado na área reservada: base %d, tamanho %d bytes.%n", id, base, tamanho);
        } else {
            long paginasAtuais = processos.values().stream().filter(p -> !p.isReservado()).mapToLong(p -> p.getPaginas().size()).sum();
            long paginas = (tamanho + TAMANHO_PAGINA - 1) / TAMANHO_PAGINA;
            if (paginasAtuais + paginas > TAMANHO_RAM_DINAMICA / TAMANHO_PAGINA + TAMANHO_SWAP / TAMANHO_PAGINA)
                throw new IllegalStateException("RAM e swap não comportam o espaço virtual solicitado.");
            processos.put(id, new ProcessoMemoria(id, tamanho, false, 0));
            System.out.printf("Processo %s criado na área dinâmica: %d páginas virtuais; carregamento sob demanda.%n", id, paginas);
        }
    }
    void terminarProcesso(String id) {
        ProcessoMemoria processo = buscar(id);
        for (QuadroMemoria quadro : quadros) if (quadro.getProcesso() == processo) quadro.liberar();
        processos.remove(id);
        System.out.println("Processo " + id + " terminado; memória e páginas liberadas.");
    }
    String traduzir(String id, long enderecoVirtual) {
        ProcessoMemoria processo = buscar(id);
        if (enderecoVirtual < 0 || enderecoVirtual >= processo.getTamanho()) throw new IllegalArgumentException("Endereço virtual fora dos limites do processo.");
        if (processo.isReservado()) {
            long fisico = processo.getEnderecoBase() + enderecoVirtual;
            return "Processo " + id + ": endereço virtual " + enderecoVirtual + " -> endereço físico " + fisico + " (área reservada).";
        }
        int numeroPagina = (int) (enderecoVirtual / TAMANHO_PAGINA);
        int deslocamento = (int) (enderecoVirtual % TAMANHO_PAGINA);
        PaginaMemoria pagina = processo.getPaginas().get(numeroPagina);
        if (pagina.getQuadro() < 0) carregarPagina(processo, pagina);
        pagina.acessar(++relogio);
        long enderecoFisico = (long) pagina.getQuadro() * TAMANHO_PAGINA + deslocamento;
        return "Processo " + id + ": página " + numeroPagina + ", deslocamento " + deslocamento + " -> quadro " + pagina.getQuadro() + ", endereço físico " + enderecoFisico + ".";
    }
    void executarPasso(String id, Long enderecoVirtual) {
        ProcessoMemoria processo = buscar(id);
        long endereco = enderecoVirtual == null ? processo.proximoEndereco() : enderecoVirtual;
        System.out.println("EXECUTE_STEP processo " + id + " endereço " + endereco);
        System.out.println(traduzir(id, endereco));
    }
    void statusReservado() {
        List<ProcessoMemoria> alocados = processos.values().stream().filter(ProcessoMemoria::isReservado)
                .sorted(Comparator.comparingLong(ProcessoMemoria::getEnderecoBase)).toList();
        long livre = TAMANHO_RESERVADO - TAMANHO_KERNEL;
        long maiorBloco = 0;
        long cursor = TAMANHO_KERNEL;
        for (ProcessoMemoria processo : alocados) {
            long buraco = processo.getEnderecoBase() - cursor;
            maiorBloco = Math.max(maiorBloco, buraco);
            livre -= processo.getTamanho(); cursor = processo.getEnderecoBase() + processo.getTamanho();
            System.out.printf("Processo %s: base=%d, limite=%d, tamanho=%d bytes%n", processo.getId(), processo.getEnderecoBase(), cursor - 1, processo.getTamanho());
        }
        long espacoFinal = TAMANHO_RESERVADO - cursor;
        maiorBloco = Math.max(maiorBloco, espacoFinal);
        long fragmentacaoExterna = Math.max(0, livre - maiorBloco);
        System.out.printf("Área reservada total: %d bytes; kernel: %d bytes; livre: %d bytes%n", TAMANHO_RESERVADO, TAMANHO_KERNEL, livre);
        System.out.println("Fragmentação interna: 0 bytes");
        System.out.println("Fragmentação externa: " + fragmentacaoExterna + " bytes");
    }
    void compactarReservado() {
        List<ProcessoMemoria> alocados = processos.values().stream().filter(ProcessoMemoria::isReservado)
                .sorted(Comparator.comparingLong(ProcessoMemoria::getEnderecoBase)).toList();
        long cursor = TAMANHO_KERNEL; int movidos = 0;
        for (ProcessoMemoria processo : alocados) {
            if (processo.getEnderecoBase() != cursor) { processo.setEnderecoBase(cursor); movidos++; }
            cursor += processo.getTamanho();
        }
        System.out.println("Compactação concluída. Processos movidos: " + movidos + ".");
        statusReservado();
    }
    void statusMemoria() {
        System.out.println("=== Área reservada ==="); statusReservado();
        System.out.println("=== Área dinâmica paginada ===");
        long bytesSolicitados = processos.values().stream().filter(p -> !p.isReservado()).mapToLong(ProcessoMemoria::getTamanho).sum();
        long bytesAlocados = processos.values().stream().filter(p -> !p.isReservado()).mapToLong(p -> (long) p.getPaginas().size() * TAMANHO_PAGINA).sum();
        long paginasNaRam = quadros.stream().filter(q -> !q.isLivre()).count();
        System.out.printf("RAM dinâmica: %d/%d bytes em uso%n", paginasNaRam * TAMANHO_PAGINA, TAMANHO_RAM_DINAMICA);
        System.out.printf("Swap: %d/%d bytes em uso%n", Math.max(0, bytesAlocados - paginasNaRam * TAMANHO_PAGINA), TAMANHO_SWAP);
        System.out.println("Páginas virtuais: " + bytesAlocados / TAMANHO_PAGINA + "; carregadas na RAM: " + paginasNaRam);
        System.out.println("Fragmentação interna: " + (bytesAlocados - bytesSolicitados) + " bytes");
        System.out.println("Fragmentação externa da área dinâmica: 0 bytes");
        imprimirTabelaPaginas();
    }
    void statusRam() {
        long carregadas = quadros.stream().filter(q -> !q.isLivre()).count();
        long totalPaginas = processos.values().stream().filter(p -> !p.isReservado()).mapToLong(p -> p.getPaginas().size()).sum();
        long alocacaoReservada = processos.values().stream().filter(ProcessoMemoria::isReservado).mapToLong(ProcessoMemoria::getTamanho).sum();
        long swap = Math.max(0, totalPaginas * TAMANHO_PAGINA - carregadas * TAMANHO_PAGINA);
        System.out.printf("Memória reservada: kernel=%d bytes, processos=%d/%d bytes%n", TAMANHO_KERNEL, alocacaoReservada, TAMANHO_RESERVADO - TAMANHO_KERNEL);
        System.out.printf("Memória dinâmica (RAM): %d/%d bytes (%d/%d quadros)%n", carregadas * TAMANHO_PAGINA, TAMANHO_RAM_DINAMICA, carregadas, quadros.size());
        System.out.printf("Swap: %d/%d bytes%n", swap, TAMANHO_SWAP);
        System.out.println("Páginas carregadas:");
        for (QuadroMemoria quadro : quadros) if (!quadro.isLivre())
            System.out.printf("Quadro %d: processo %s, página %d%n", quadro.getNumero(), quadro.getProcesso().getId(), quadro.getPagina().getNumero());
        if (carregadas == 0) System.out.println("Nenhuma.");
    }
    private void imprimirTabelaPaginas() {
        System.out.println("Tabela de páginas:");
        for (ProcessoMemoria processo : processos.values()) if (!processo.isReservado()) {
            for (PaginaMemoria pagina : processo.getPaginas()) System.out.printf("Processo %s | página %d | %s%n", processo.getId(), pagina.getNumero(), pagina.getQuadro() < 0 ? "SWAP / não carregada" : "quadro " + pagina.getQuadro());
        }
    }
    private void carregarPagina(ProcessoMemoria processo, PaginaMemoria pagina) {
        System.out.printf("PAGE FAULT: processo %s, página %d não está na RAM.%n", processo.getId(), pagina.getNumero());
        QuadroMemoria quadro = quadros.stream().filter(QuadroMemoria::isLivre).findFirst().orElse(null);
        if (quadro == null) {
            quadro = quadros.stream().min(Comparator.comparingLong(q -> q.getPagina().getUltimoUso())).orElseThrow();
            ProcessoMemoria removido = quadro.getProcesso(); PaginaMemoria vitima = quadro.getPagina();
            System.out.printf("LRU: removendo processo %s página %d do quadro %d para swap.%n", removido.getId(), vitima.getNumero(), quadro.getNumero());
            vitima.descarregar();
        }
        quadro.carregar(processo, pagina); pagina.carregar(quadro.getNumero(), ++relogio);
        System.out.printf("Carregada página %d do processo %s no quadro %d.%n", pagina.getNumero(), processo.getId(), quadro.getNumero());
    }
    private long encontrarEndereco(long tamanho) {
        List<ProcessoMemoria> alocados = processos.values().stream().filter(ProcessoMemoria::isReservado)
                .sorted(Comparator.comparingLong(ProcessoMemoria::getEnderecoBase)).toList();
        long cursor = TAMANHO_KERNEL;
        for (ProcessoMemoria processo : alocados) {
            if (processo.getEnderecoBase() - cursor >= tamanho) return cursor;
            cursor = processo.getEnderecoBase() + processo.getTamanho();
        }
        return TAMANHO_RESERVADO - cursor >= tamanho ? cursor : -1;
    }
    private ProcessoMemoria buscar(String id) {
        ProcessoMemoria processo = processos.get(id);
        if (processo == null) throw new IllegalArgumentException("Processo não encontrado: " + id);
        return processo;
    }
}

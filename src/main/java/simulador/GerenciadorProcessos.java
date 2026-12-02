package simulador;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

class GerenciadorProcessos {
    private static final long MEMORIA_POR_PROCESSO = 16L * 1024;
    private final Map<Integer, ProcessoCPU> processos = new LinkedHashMap<>();
    private final Map<String, Mutex> mutexes = new LinkedHashMap<>();
    private final Escalonador escalonador = new Escalonador();
    private final GerenciadorMemoria memoria;
    private int proximoPid = 1;
    private long relogio;
    private long ciclosCPU;
    private long trocasContexto;
    private ProcessoCPU ultimoExecutado;

    GerenciadorProcessos(GerenciadorMemoria memoria) { this.memoria = memoria; }
    void configurarQuantum(int quantum) { escalonador.configurarQuantum(quantum); }
    void criar(String nome, int burst, int prioridade, String tipo, Syscall syscall) {
        if (nome == null || nome.isBlank() || burst <= 0 || prioridade < 0) throw new IllegalArgumentException("Nome, burst e prioridade devem ser válidos.");
        if (!tipo.equalsIgnoreCase("critical") && !tipo.equalsIgnoreCase("normal")) throw new IllegalArgumentException("Tipo deve ser critical ou normal.");
        if (syscall != null && syscall.getInstante() > burst) throw new IllegalArgumentException("O instante da syscall não pode exceder o burst.");
        int pid = proximoPid;
        memoria.criarProcesso(idMemoria(pid), MEMORIA_POR_PROCESSO, false);
        ProcessoCPU processo = new ProcessoCPU(pid, nome, burst, prioridade, tipo.toLowerCase(), relogio, syscall);
        processos.put(pid, processo); proximoPid++;
        mudarEstado(processo, EstadoProcesso.PRONTO); escalonador.adicionar(processo);
    }
    void terminar(String identificador) {
        ProcessoCPU processo = buscar(identificador);
        if (processo.getEstado() == EstadoProcesso.CONCLUIDO) throw new IllegalStateException("Processo já concluído.");
        mudarEstado(processo, EstadoProcesso.CONCLUIDO); processo.concluir(relogio);
        escalonador.remover(processo);
        limparMutexes(processo);
        memoria.terminarProcesso(idMemoria(processo.getPid()));
    }
    boolean possui(String identificador) {
        try { buscar(identificador); return true; } catch (IllegalArgumentException erro) { return false; }
    }
    void executar(Integer maxPassos) {
        int passosRestantes = maxPassos == null ? Integer.MAX_VALUE : maxPassos;
        if (passosRestantes <= 0) throw new IllegalArgumentException("A quantidade de passos deve ser positiva.");
        while (passosRestantes > 0) {
            ProcessoCPU processo = escalonador.proximo();
            if (processo == null) {
                boolean haBloqueioTemporizado = processos.values().stream()
                        .anyMatch(p -> p.getEstado() == EstadoProcesso.BLOQUEADO && p.getBloqueioRestante() > 0);
                if (!haBloqueioTemporizado) break;
                avancarTempoSemCPU();
                if (maxPassos != null) passosRestantes--;
                continue;
            }
            if (ultimoExecutado != null && ultimoExecutado != processo) trocasContexto++;
            mudarEstado(processo, EstadoProcesso.EXECUTANDO);
            if (processo.getTempoRestante() == 0) {
                concluir(processo);
                ultimoExecutado = processo;
                continue;
            }
            int usados = 0;
            while (usados < escalonador.getQuantum() && processo.getEstado() == EstadoProcesso.EXECUTANDO && passosRestantes > 0) {
                executarTick(processo); usados++; passosRestantes--;
                if (dispararSyscall(processo)) break;
                if (processo.getTempoRestante() == 0) {
                    concluir(processo);
                    break;
                }
            }
            ultimoExecutado = processo;
            if (processo.getEstado() == EstadoProcesso.EXECUTANDO) {
                mudarEstado(processo, EstadoProcesso.PRONTO); escalonador.recolocar(processo);
            }
            if (maxPassos == null && !escalonador.temProntos() && processos.values().stream().noneMatch(p -> p.getEstado() == EstadoProcesso.BLOQUEADO && p.getBloqueioRestante() > 0)) break;
        }
    }
    void criarMutex(String nome) {
        if (nome == null || nome.isBlank() || mutexes.putIfAbsent(nome, new Mutex(nome)) != null) throw new IllegalArgumentException("Nome inválido ou mutex já existente.");
        System.out.println("Mutex criado: " + nome);
    }
    void lock(String identificador, String nomeMutex) {
        ProcessoCPU processo = buscar(identificador); Mutex mutex = buscarMutex(nomeMutex);
        if (processo.getEstado() == EstadoProcesso.CONCLUIDO) throw new IllegalStateException("Processo já concluído.");
        if (mutex.estaLivre()) { mutex.adquirir(processo); System.out.println(processo.getNome() + " adquiriu " + nomeMutex + "."); }
        else if (mutex.getDono() == processo) throw new IllegalStateException("Processo já possui esse mutex.");
        else { escalonador.remover(processo); mutex.getFila().add(processo); mudarEstado(processo, EstadoProcesso.BLOQUEADO); processo.bloquear(0); System.out.println(processo.getNome() + " bloqueado aguardando " + nomeMutex + "."); }
    }
    void unlock(String identificador, String nomeMutex) {
        ProcessoCPU processo = buscar(identificador); Mutex mutex = buscarMutex(nomeMutex);
        if (mutex.getDono() != processo) throw new IllegalStateException("O processo não possui esse mutex.");
        mutex.liberar(); System.out.println(processo.getNome() + " liberou " + nomeMutex + ".");
        if (!mutex.getFila().isEmpty()) {
            ProcessoCPU seguinte = mutex.getFila().remove(); mutex.adquirir(seguinte);
            mudarEstado(seguinte, EstadoProcesso.PRONTO); escalonador.adicionar(seguinte);
        }
    }
    void mostrarProcessos() {
        if (processos.isEmpty()) { System.out.println("Nenhum processo cadastrado."); return; }
        for (ProcessoCPU p : processos.values()) System.out.printf("PID %d | %s | %s | burst %d | restante %d | prioridade %d | %s | %s%n", p.getPid(), p.getNome(), p.getTipo(), p.getBurstTime(), p.getTempoRestante(), p.getPrioridade(), p.getEstado(), p.getSyscall() == null ? "sem syscall" : "syscall em " + p.getSyscall().getInstante());
    }
    void mostrarFilas() { System.out.println(escalonador.filasComoTexto()); }
    void metricas() {
        List<ProcessoCPU> concluidos = processos.values().stream().filter(p -> p.getEstado() == EstadoProcesso.CONCLUIDO).toList();
        double wt = concluidos.stream().mapToLong(ProcessoCPU::getTempoEspera).average().orElse(0);
        double tat = concluidos.stream().mapToLong(ProcessoCPU::getTurnaround).average().orElse(0);
        System.out.println("Métricas dos processos concluídos:");
        if (concluidos.isEmpty()) System.out.println("Nenhum processo concluído ainda.");
        for (ProcessoCPU p : concluidos) System.out.printf("PID %d %s | WT=%d | Turnaround=%d%n", p.getPid(), p.getNome(), p.getTempoEspera(), p.getTurnaround());
        System.out.printf("Tempo médio de espera: %.2f%nTempo médio de retorno: %.2f%n", wt, tat);
        System.out.println("Trocas de contexto: " + trocasContexto);
        System.out.printf("Utilização da CPU: %.2f%%%n", relogio == 0 ? 0 : 100.0 * ciclosCPU / relogio);
    }
    private void executarTick(ProcessoCPU processo) {
        for (ProcessoCPU pronto : processos.values()) if (pronto.getEstado() == EstadoProcesso.PRONTO) pronto.esperarTick();
        long endereco = ThreadLocalRandom.current().nextLong(MEMORIA_POR_PROCESSO);
        memoria.executarPasso(idMemoria(processo.getPid()), endereco);
        processo.executarTick(); ciclosCPU++; relogio++;
        System.out.printf("CPU: PID %d (%s), restante %d/%d.%n", processo.getPid(), processo.getNome(), processo.getTempoRestante(), processo.getBurstTime());
        desbloquearPorTempo();
    }
    private boolean dispararSyscall(ProcessoCPU processo) {
        Syscall syscall = processo.getSyscall();
        if (syscall == null || processo.isSyscallExecutada() || processo.getTempoExecutado() < syscall.getInstante()) return false;
        processo.marcarSyscallExecutada(); processo.bloquear(syscall.getDuracao());
        mudarEstado(processo, EstadoProcesso.BLOQUEADO);
        System.out.printf("Syscall: PID %d bloqueado por %d passos.%n", processo.getPid(), syscall.getDuracao());
        return true;
    }
    private void avancarTempoSemCPU() {
        for (ProcessoCPU processo : processos.values()) if (processo.getEstado() == EstadoProcesso.PRONTO) processo.esperarTick();
        relogio++; desbloquearPorTempo();
    }
    private void desbloquearPorTempo() {
        for (ProcessoCPU processo : processos.values()) if (processo.getEstado() == EstadoProcesso.BLOQUEADO && processo.getBloqueioRestante() > 0) {
            processo.tickBloqueio();
            if (processo.getBloqueioRestante() == 0) { mudarEstado(processo, EstadoProcesso.PRONTO); escalonador.adicionar(processo); }
        }
    }
    private void mudarEstado(ProcessoCPU processo, EstadoProcesso estado) {
        System.out.println(processo.getEstado() + " -> " + estado + " | PID " + processo.getPid() + " " + processo.getNome());
        processo.setEstado(estado);
    }
    private void concluir(ProcessoCPU processo) {
        mudarEstado(processo, EstadoProcesso.CONCLUIDO); processo.concluir(relogio);
        escalonador.remover(processo); limparMutexes(processo);
        memoria.terminarProcesso(idMemoria(processo.getPid()));
    }
    private ProcessoCPU buscar(String identificador) {
        try { int pid = Integer.parseInt(identificador); ProcessoCPU p = processos.get(pid); if (p != null) return p; } catch (NumberFormatException ignored) { }
        return processos.values().stream().filter(p -> p.getNome().equals(identificador)).findFirst().orElseThrow(() -> new IllegalArgumentException("Processo não encontrado: " + identificador));
    }
    private Mutex buscarMutex(String nome) { Mutex m = mutexes.get(nome); if (m == null) throw new IllegalArgumentException("Mutex não encontrado: " + nome); return m; }
    private void limparMutexes(ProcessoCPU processo) {
        for (Mutex mutex : mutexes.values()) {
            mutex.getFila().remove(processo);
            if (mutex.getDono() == processo) {
                mutex.liberar();
                if (!mutex.getFila().isEmpty()) {
                    ProcessoCPU seguinte = mutex.getFila().remove(); mutex.adquirir(seguinte);
                    mudarEstado(seguinte, EstadoProcesso.PRONTO); escalonador.adicionar(seguinte);
                }
            }
        }
    }
    private String idMemoria(int pid) { return "CPU_" + pid; }
}

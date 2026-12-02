package simulador;

class ProcessoCPU {
    private final int pid;
    private final String nome;
    private final int burstTime;
    private int tempoRestante;
    private final int prioridade;
    private final String tipo;
    private EstadoProcesso estado = EstadoProcesso.NOVO;
    private final long chegada;
    private long tempoEspera;
    private long turnaround;
    private int tempoExecutado;
    private final Syscall syscall;
    private int bloqueioRestante;
    private boolean syscallExecutada;
    private final ThreadSimulada thread;

    ProcessoCPU(int pid, String nome, int burst, int prioridade, String tipo, long chegada, Syscall syscall) {
        this.pid = pid; this.nome = nome; burstTime = burst; tempoRestante = burst;
        this.prioridade = prioridade; this.tipo = tipo; this.chegada = chegada; this.syscall = syscall;
        thread = new ThreadSimulada(pid, this);
    }
    int getPid() { return pid; }
    String getNome() { return nome; }
    int getBurstTime() { return burstTime; }
    int getTempoRestante() { return tempoRestante; }
    int getPrioridade() { return prioridade; }
    String getTipo() { return tipo; }
    EstadoProcesso getEstado() { return estado; }
    long getChegada() { return chegada; }
    long getTempoEspera() { return tempoEspera; }
    long getTurnaround() { return turnaround; }
    int getTempoExecutado() { return tempoExecutado; }
    Syscall getSyscall() { return syscall; }
    int getBloqueioRestante() { return bloqueioRestante; }
    boolean isSyscallExecutada() { return syscallExecutada; }
    ThreadSimulada getThread() { return thread; }
    void setEstado(EstadoProcesso estado) { this.estado = estado; }
    void executarTick() { tempoRestante--; tempoExecutado++; }
    void esperarTick() { tempoEspera++; }
    void bloquear(int duracao) { bloqueioRestante = duracao; }
    void marcarSyscallExecutada() { syscallExecutada = true; }
    void tickBloqueio() { if (bloqueioRestante > 0) bloqueioRestante--; }
    void concluir(long tempoAtual) { turnaround = tempoAtual - chegada; }
}

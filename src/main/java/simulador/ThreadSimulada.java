package simulador;

class ThreadSimulada {
    private final int id;
    private final ProcessoCPU processo;
    ThreadSimulada(int id, ProcessoCPU processo) { this.id = id; this.processo = processo; }
    int getId() { return id; }
    ProcessoCPU getProcesso() { return processo; }
}

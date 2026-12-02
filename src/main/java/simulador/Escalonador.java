package simulador;

import java.util.ArrayDeque;
import java.util.Map;
import java.util.TreeMap;

class Escalonador {
    private final Map<Integer, ArrayDeque<ProcessoCPU>> filas = new TreeMap<>();
    private int quantum = 2;

    void configurarQuantum(int quantum) {
        if (quantum <= 0) throw new IllegalArgumentException("O quantum deve ser maior que zero.");
        this.quantum = quantum;
    }
    int getQuantum() { return quantum; }
    void adicionar(ProcessoCPU processo) { filas.computeIfAbsent(processo.getPrioridade(), p -> new ArrayDeque<>()).addLast(processo); }
    ProcessoCPU proximo() {
        var entrada = filas.entrySet().stream().filter(e -> !e.getValue().isEmpty()).findFirst().orElse(null);
        while (entrada != null && !entrada.getValue().isEmpty()) {
            ProcessoCPU processo = entrada.getValue().removeFirst();
            if (processo.getEstado() == EstadoProcesso.PRONTO) return processo;
            entrada = filas.entrySet().stream().filter(e -> !e.getValue().isEmpty()).findFirst().orElse(null);
        }
        return null;
    }
    void recolocar(ProcessoCPU processo) { adicionar(processo); }
    void remover(ProcessoCPU processo) { filas.values().forEach(fila -> fila.removeIf(candidato -> candidato == processo)); }
    boolean temProntos() { return filas.values().stream().anyMatch(f -> !f.isEmpty()); }
    String filasComoTexto() {
        if (!temProntos()) return "Nenhum processo pronto.";
        StringBuilder texto = new StringBuilder();
        filas.forEach((prioridade, fila) -> { if (!fila.isEmpty()) texto.append("Prioridade ").append(prioridade).append(": ").append(fila.stream().map(p -> p.getNome() + "(PID " + p.getPid() + ")").toList()).append(System.lineSeparator()); });
        return texto.toString().stripTrailing();
    }
}

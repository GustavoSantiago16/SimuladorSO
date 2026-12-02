package simulador;

import java.util.ArrayDeque;
import java.util.Queue;

class Mutex {
    private final String nome;
    private ProcessoCPU dono;
    private final Queue<ProcessoCPU> fila = new ArrayDeque<>();
    Mutex(String nome) { this.nome = nome; }
    String getNome() { return nome; }
    ProcessoCPU getDono() { return dono; }
    Queue<ProcessoCPU> getFila() { return fila; }
    boolean estaLivre() { return dono == null; }
    void adquirir(ProcessoCPU processo) { dono = processo; }
    void liberar() { dono = null; }
}

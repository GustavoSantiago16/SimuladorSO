package simulador;

import java.util.concurrent.ThreadLocalRandom;

class Syscall {
    private final int instante;
    private final int duracao;

    Syscall(int instante, int duracao) {
        if (instante <= 0 || duracao <= 0) throw new IllegalArgumentException("Instante e duração de syscall devem ser positivos.");
        this.instante = instante; this.duracao = duracao;
    }
    static Syscall aleatoria(int burst) {
        int instante = ThreadLocalRandom.current().nextInt(1, burst + 1);
        int duracao = ThreadLocalRandom.current().nextInt(1, 5);
        return new Syscall(instante, duracao);
    }
    int getInstante() { return instante; }
    int getDuracao() { return duracao; }
}

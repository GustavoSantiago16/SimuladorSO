package simulador;

class PaginaMemoria {
    private final int numero;
    private int quadro = -1;
    private long ultimoUso;

    PaginaMemoria(int numero) { this.numero = numero; }
    int getNumero() { return numero; }
    int getQuadro() { return quadro; }
    long getUltimoUso() { return ultimoUso; }
    void carregar(int quadro, long instante) { this.quadro = quadro; ultimoUso = instante; }
    void acessar(long instante) { ultimoUso = instante; }
    void descarregar() { quadro = -1; }
}

package simulador;

class QuadroMemoria {
    private final int numero;
    private ProcessoMemoria processo;
    private PaginaMemoria pagina;

    QuadroMemoria(int numero) { this.numero = numero; }
    int getNumero() { return numero; }
    ProcessoMemoria getProcesso() { return processo; }
    PaginaMemoria getPagina() { return pagina; }
    boolean isLivre() { return pagina == null; }
    void carregar(ProcessoMemoria processo, PaginaMemoria pagina) { this.processo = processo; this.pagina = pagina; }
    void liberar() { processo = null; pagina = null; }
}

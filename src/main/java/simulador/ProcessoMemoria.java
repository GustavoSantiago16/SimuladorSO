package simulador;

import java.util.ArrayList;
import java.util.List;

class ProcessoMemoria {
    private final String id;
    private final long tamanho;
    private final boolean reservado;
    private long enderecoBase;
    private long proximoPasso;
    private final List<PaginaMemoria> paginas = new ArrayList<>();

    ProcessoMemoria(String id, long tamanho, boolean reservado, long enderecoBase) {
        this.id = id; this.tamanho = tamanho; this.reservado = reservado; this.enderecoBase = enderecoBase;
        if (!reservado) {
            int quantidade = Math.toIntExact((tamanho + GerenciadorMemoria.TAMANHO_PAGINA - 1) / GerenciadorMemoria.TAMANHO_PAGINA);
            for (int i = 0; i < quantidade; i++) paginas.add(new PaginaMemoria(i));
        }
    }
    String getId() { return id; }
    long getTamanho() { return tamanho; }
    boolean isReservado() { return reservado; }
    long getEnderecoBase() { return enderecoBase; }
    void setEnderecoBase(long enderecoBase) { this.enderecoBase = enderecoBase; }
    List<PaginaMemoria> getPaginas() { return paginas; }
    long proximoEndereco() { long atual = proximoPasso; proximoPasso = (proximoPasso + 1) % tamanho; return atual; }
}

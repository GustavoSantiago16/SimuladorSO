package simulador;

import java.time.LocalDateTime;

class RequisicaoIO {
    private final TipoRequisicaoIO tipo;
    private final Arquivo arquivo;
    private final int trilha;
    private final long tamanho;
    private final LocalDateTime horarioCriacao;

    RequisicaoIO(TipoRequisicaoIO tipo, Arquivo arquivo, int trilha, long tamanho) {
        this.tipo = tipo;
        this.arquivo = arquivo;
        this.trilha = trilha;
        this.tamanho = tamanho;
        horarioCriacao = LocalDateTime.now();
    }
    TipoRequisicaoIO getTipo() { return tipo; }
    Arquivo getArquivo() { return arquivo; }
    int getTrilha() { return trilha; }
    long getTamanho() { return tamanho; }
    LocalDateTime getHorarioCriacao() { return horarioCriacao; }
}

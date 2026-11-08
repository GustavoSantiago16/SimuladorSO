package simulador;

import java.util.ArrayList;
import java.util.List;

class EscalonadorFCFS {
    static final int POSICAO_INICIAL = 53;

    Resultado escalonar(List<RequisicaoIO> fila, int posicaoInicial) {
        List<RequisicaoIO> atendimento = new ArrayList<>(fila);
        int posicao = posicaoInicial;
        int movimento = 0;
        for (RequisicaoIO requisicao : atendimento) {
            movimento += Math.abs(requisicao.getTrilha() - posicao);
            posicao = requisicao.getTrilha();
        }
        return new Resultado(atendimento, movimento, posicao);
    }
    record Resultado(List<RequisicaoIO> requisicoes, int movimentoTotal, int posicaoFinal) { }
}

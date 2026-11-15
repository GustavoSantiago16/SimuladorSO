package simulador;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

class GerenciadorIO {
    private final Disco disco;
    private final Deque<RequisicaoIO> fila = new ArrayDeque<>();
    private final List<DiscoFisico> discos = List.of(new DiscoFisico(1), new DiscoFisico(2));
    private final EscalonadorFCFS escalonador = new EscalonadorFCFS();
    private final Criptografia criptografia = new Criptografia();
    private int posicaoCabeca = EscalonadorFCFS.POSICAO_INICIAL;

    GerenciadorIO(Disco disco) { this.disco = disco; }
    List<RequisicaoIO> getFila() { return List.copyOf(fila); }
    int getPosicaoCabeca() { return posicaoCabeca; }
    List<DiscoFisico> getDiscos() { return discos; }
    String conteudoArmazenado(Arquivo arquivo) {
        return discos.stream().filter(DiscoFisico::isDisponivel).map(d -> d.conteudoArmazenado(arquivo))
                .filter(java.util.Objects::nonNull).findFirst().orElse("indisponível");
    }

    List<Integer> alocar(Arquivo arquivo, int quantidade) {
        exigirDiscoDisponivel();
        List<Integer> blocos = disco.alocar(arquivo, quantidade);
        espelhar(arquivo);
        return blocos;
    }
    void escrever(Arquivo arquivo) {
        exigirDiscoDisponivel();
        espelhar(arquivo);
        registrar(TipoRequisicaoIO.ESCRITA, arquivo, trilhaArquivo(arquivo), arquivo.getINode().getTamanhoBytes());
    }
    void liberar(Arquivo arquivo) {
        exigirDiscoDisponivel();
        registrar(TipoRequisicaoIO.ESCRITA, arquivo, trilhaArquivo(arquivo), arquivo.getINode().getTamanhoBytes());
        disco.liberar(arquivo);
        discos.forEach(d -> d.remover(arquivo));
    }
    void liberarBlocos(Arquivo arquivo, List<Integer> numeros) {
        exigirDiscoDisponivel();
        disco.liberarNumeros(numeros);
    }
    int ler(Arquivo arquivo) {
        DiscoFisico origem = discos.stream().filter(d -> d.contem(arquivo)).findFirst()
                .orElseThrow(() -> new IllegalStateException("Arquivo indisponível nos discos RAID."));
        registrar(TipoRequisicaoIO.LEITURA, arquivo, trilhaArquivo(arquivo), arquivo.getINode().getTamanhoBytes());
        return origem.getNumero();
    }
    String lerConteudo(Arquivo arquivo) {
        DiscoFisico origem = discos.stream().filter(d -> d.contem(arquivo)).findFirst()
                .orElseThrow(() -> new IllegalStateException("Arquivo indisponível nos discos RAID."));
        registrar(TipoRequisicaoIO.LEITURA, arquivo, trilhaArquivo(arquivo), arquivo.getINode().getTamanhoBytes());
        return criptografia.descriptografar(origem.ler(arquivo));
    }
    EscalonadorFCFS.Resultado escalonar() {
        List<RequisicaoIO> pendentes = new ArrayList<>(fila);
        EscalonadorFCFS.Resultado resultado = escalonador.escalonar(pendentes, posicaoCabeca);
        fila.clear();
        posicaoCabeca = resultado.posicaoFinal();
        return resultado;
    }
    void falharDisco(int numero) { buscarDisco(numero).falhar(); }
    int recuperarDiscos() {
        var espelho = discos.stream().filter(DiscoFisico::isDisponivel)
                .findFirst().orElseThrow(() -> new IllegalStateException("Nenhum disco disponível para recuperar o espelho."))
                .arquivosDisponiveis();
        int recuperados = 0;
        for (DiscoFisico discoFisico : discos) {
            if (!discoFisico.isDisponivel()) { discoFisico.recuperar(espelho); recuperados++; }
        }
        return recuperados;
    }
    private void espelhar(Arquivo arquivo) {
        String cifrado = criptografia.criptografar(arquivo.getConteudo());
        discos.stream().filter(DiscoFisico::isDisponivel).forEach(d -> d.gravar(arquivo, cifrado));
    }
    private int trilhaArquivo(Arquivo arquivo) {
        List<Integer> blocos = arquivo.getINode().getBlocos();
        return blocos.isEmpty() ? posicaoCabeca : disco.getBlocos().get(blocos.get(0)).getTrilha();
    }
    private void registrar(TipoRequisicaoIO tipo, Arquivo arquivo, int trilha, long tamanho) {
        fila.addLast(new RequisicaoIO(tipo, arquivo, trilha, tamanho));
    }
    private void exigirDiscoDisponivel() {
        if (discos.stream().noneMatch(DiscoFisico::isDisponivel)) throw new IllegalStateException("Nenhum disco RAID disponível para gravação.");
    }
    private DiscoFisico buscarDisco(int numero) {
        return discos.stream().filter(d -> d.getNumero() == numero).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("O número do disco deve ser 1 ou 2."));
    }
}

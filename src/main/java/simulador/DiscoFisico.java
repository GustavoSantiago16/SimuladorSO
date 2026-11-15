package simulador;

import java.util.HashMap;
import java.util.Map;

class DiscoFisico {
    private final int numero;
    private boolean disponivel = true;
    private final Map<Arquivo, String> arquivos = new HashMap<>();

    DiscoFisico(int numero) { this.numero = numero; }
    int getNumero() { return numero; }
    boolean isDisponivel() { return disponivel; }
    int quantidadeArquivos() { return arquivos.size(); }
    Map<Arquivo, String> arquivosDisponiveis() { return Map.copyOf(arquivos); }
    void falhar() { disponivel = false; }
    void recuperar(Map<Arquivo, String> espelho) { arquivos.clear(); arquivos.putAll(espelho); disponivel = true; }
    void gravar(Arquivo arquivo, String conteudoCifrado) { if (disponivel) arquivos.put(arquivo, conteudoCifrado); }
    void remover(Arquivo arquivo) { arquivos.remove(arquivo); }
    boolean contem(Arquivo arquivo) { return disponivel && arquivos.containsKey(arquivo); }
    String ler(Arquivo arquivo) { return disponivel ? arquivos.get(arquivo) : null; }
    String conteudoArmazenado(Arquivo arquivo) { return arquivos.get(arquivo); }
}

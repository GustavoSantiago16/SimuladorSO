package simulador;

import java.util.HashSet;
import java.util.Set;

class DiscoFisico {
    private final int numero;
    private boolean disponivel = true;
    private final Set<Arquivo> arquivos = new HashSet<>();

    DiscoFisico(int numero) { this.numero = numero; }
    int getNumero() { return numero; }
    boolean isDisponivel() { return disponivel; }
    int quantidadeArquivos() { return arquivos.size(); }
    Set<Arquivo> arquivosDisponiveis() { return Set.copyOf(arquivos); }
    void falhar() { disponivel = false; }
    void recuperar(Set<Arquivo> espelho) { arquivos.clear(); arquivos.addAll(espelho); disponivel = true; }
    void gravar(Arquivo arquivo) { if (disponivel) arquivos.add(arquivo); }
    void remover(Arquivo arquivo) { arquivos.remove(arquivo); }
    boolean contem(Arquivo arquivo) { return disponivel && arquivos.contains(arquivo); }
}

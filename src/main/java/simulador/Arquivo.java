package simulador;

class Arquivo extends NoSistema {
    private final INode inode;
    private String conteudo;
    private boolean criptografado;

    Arquivo(String nome, Diretorio pai, long tamanhoBytes) {
        super(nome, pai);
        inode = new INode(tamanhoBytes);
        conteudo = "Conteúdo simulado de " + nome;
    }
    @Override boolean isDiretorio() { return false; }
    INode getINode() { return inode; }
    String getConteudo() { return conteudo; }
    void setConteudo(String conteudo) { this.conteudo = conteudo; }
    boolean isCriptografado() { return criptografado; }
    void setCriptografado(boolean criptografado) { this.criptografado = criptografado; }
}

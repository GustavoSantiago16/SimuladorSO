package simulador;

abstract class NoSistema {
    private String nome;
    private Diretorio pai;
    private String proprietario = "root";
    private String grupo = "root";
    private int permissoes = 0755;

    NoSistema(String nome, Diretorio pai) {
        this.nome = nome;
        this.pai = pai;
    }

    String getNome() { return nome; }
    Diretorio getPai() { return pai; }
    void setNome(String nome) { this.nome = nome; }
    void setPai(Diretorio pai) { this.pai = pai; }
    String getProprietario() { return proprietario; }
    String getGrupo() { return grupo; }
    int getPermissoes() { return permissoes; }
    void setAcesso(String proprietario, String grupo, int permissoes) { this.proprietario = proprietario; this.grupo = grupo; this.permissoes = permissoes; }
    abstract boolean isDiretorio();
}

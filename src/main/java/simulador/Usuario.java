package simulador;

class Usuario {
    private final String nome;
    private String hashSenha;
    private final Grupo grupo;
    private ModoExecucao modoExecucao = ModoExecucao.MODO_USUARIO;

    Usuario(String nome, String hashSenha, Grupo grupo) { this.nome = nome; this.hashSenha = hashSenha; this.grupo = grupo; }
    String getNome() { return nome; }
    String getHashSenha() { return hashSenha; }
    Grupo getGrupo() { return grupo; }
    ModoExecucao getModoExecucao() { return modoExecucao; }
    void setHashSenha(String hashSenha) { this.hashSenha = hashSenha; }
    void setModoExecucao(ModoExecucao modo) { modoExecucao = modo; }
}

package simulador;

class Sessao {
    private Usuario usuario;
    Usuario getUsuario() { return usuario; }
    boolean isAutenticada() { return usuario != null; }
    void iniciar(Usuario usuario) {
        this.usuario = usuario;
        usuario.setModoExecucao(isRoot() ? ModoExecucao.MODO_KERNEL : ModoExecucao.MODO_USUARIO);
    }
    void encerrar() { if (usuario != null) usuario.setModoExecucao(ModoExecucao.MODO_USUARIO); usuario = null; }
    boolean isRoot() { return usuario != null && usuario.getNome().equals("root"); }
}

package simulador;

class Seguranca {
    private final GerenciadorUsuarios usuarios = new GerenciadorUsuarios();
    GerenciadorUsuarios getUsuarios() { return usuarios; }
    Sessao getSessao() { return usuarios.getSessao(); }
    Usuario exigirSessao() {
        Usuario usuario = getSessao().getUsuario();
        if (usuario == null) throw new SecurityException("Faça login antes de usar o sistema.");
        return usuario;
    }
    void exigirRoot() {
        if (!getSessao().isRoot()) throw new SecurityException("Operação administrativa exige root.");
        getSessao().getUsuario().setModoExecucao(ModoExecucao.MODO_KERNEL);
    }
    void finalizarComando() {
        Usuario usuario = getSessao().getUsuario();
        if (usuario != null) usuario.setModoExecucao(getSessao().isRoot()
                ? ModoExecucao.MODO_KERNEL : ModoExecucao.MODO_USUARIO);
    }
    boolean pode(NoSistema no, int bit) {
        Usuario usuario = exigirSessao();
        if (usuario.getNome().equals("root")) return true;
        int shift = no.getProprietario().equals(usuario.getNome()) ? 6 : no.getGrupo().equals(usuario.getGrupo().getNome()) ? 3 : 0;
        return (no.getPermissoes() >> shift & bit) == bit;
    }
    void exigirPermissao(NoSistema no, int bit, String operacao) {
        if (!pode(no, bit)) throw new SecurityException("Permissão negada para " + operacao + ".");
    }
}

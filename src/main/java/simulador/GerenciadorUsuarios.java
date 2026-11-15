package simulador;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

class GerenciadorUsuarios {
    private final Map<String, Grupo> grupos = new LinkedHashMap<>();
    private final Map<String, Usuario> usuarios = new LinkedHashMap<>();
    private final SecureRandom aleatorio = new SecureRandom();
    private final Sessao sessao = new Sessao();

    GerenciadorUsuarios() {
        Grupo root = new Grupo("root"); grupos.put("root", root);
        usuarios.put("root", new Usuario("root", hashSenha("root"), root));
    }
    Sessao getSessao() { return sessao; }
    void criarGrupo(String nome) {
        validarNome(nome);
        if (grupos.putIfAbsent(nome, new Grupo(nome)) != null) throw new IllegalArgumentException("Grupo já existe.");
    }
    void criarUsuario(String nome, String senha, String nomeGrupo) {
        validarNome(nome);
        Grupo grupo = grupos.get(nomeGrupo);
        if (grupo == null) throw new IllegalArgumentException("Grupo não encontrado.");
        if (usuarios.containsKey(nome)) throw new IllegalArgumentException("Usuário já existe.");
        usuarios.put(nome, new Usuario(nome, hashSenha(senha), grupo));
    }
    void autenticar(String nome, String senha) {
        Usuario usuario = usuarios.get(nome);
        if (usuario == null || !validarSenha(usuario.getHashSenha(), senha))
            throw new IllegalArgumentException("Usuário ou senha inválidos.");
        sessao.iniciar(usuario);
    }
    void alterarSenha(String nome, String senha) {
        Usuario usuario = usuarios.get(nome);
        if (usuario == null) throw new IllegalArgumentException("Usuário não encontrado.");
        usuario.setHashSenha(hashSenha(senha));
    }
    Grupo grupo(String nome) { return grupos.get(nome); }
    boolean existeUsuario(String nome) { return usuarios.containsKey(nome); }
    private String hashSenha(String senha) {
        byte[] salt = new byte[16]; aleatorio.nextBytes(salt);
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(concatenar(salt, senha.getBytes(StandardCharsets.UTF_8)));
            return Base64.getEncoder().encodeToString(salt) + ":" + Base64.getEncoder().encodeToString(hash);
        } catch (Exception erro) { throw new IllegalStateException(erro); }
    }
    private boolean validarSenha(String salvo, String senha) {
        try {
            String[] partes = salvo.split(":");
            byte[] salt = Base64.getDecoder().decode(partes[0]);
            byte[] hashEsperado = Base64.getDecoder().decode(partes[1]);
            byte[] hashAtual = MessageDigest.getInstance("SHA-256").digest(concatenar(salt, senha.getBytes(StandardCharsets.UTF_8)));
            return MessageDigest.isEqual(hashEsperado, hashAtual);
        } catch (Exception erro) { return false; }
    }
    private byte[] concatenar(byte[] a, byte[] b) {
        byte[] resultado = new byte[a.length + b.length]; System.arraycopy(a, 0, resultado, 0, a.length); System.arraycopy(b, 0, resultado, a.length, b.length); return resultado;
    }
    private void validarNome(String nome) {
        if (nome == null || nome.isBlank() || nome.contains("/")) throw new IllegalArgumentException("Nome inválido.");
    }
}

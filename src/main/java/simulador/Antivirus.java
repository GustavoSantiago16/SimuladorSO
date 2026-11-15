package simulador;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.IdentityHashMap;
import java.util.Map;

class Antivirus {
    private final Map<Arquivo, String> hashes = new IdentityHashMap<>();
    void registrar(Arquivo arquivo) { hashes.put(arquivo, hash(arquivo.getConteudo())); }
    boolean verificar(Arquivo arquivo) { return hash(arquivo.getConteudo()).equals(hashes.get(arquivo)); }
    private String hash(String conteudo) {
        try {
            byte[] bytes = MessageDigest.getInstance("SHA-256").digest(conteudo.getBytes(StandardCharsets.UTF_8));
            StringBuilder resultado = new StringBuilder();
            for (byte b : bytes) resultado.append(String.format("%02x", b));
            return resultado.toString();
        } catch (Exception erro) { throw new IllegalStateException(erro); }
    }
}

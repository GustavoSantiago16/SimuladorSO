package simulador;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

class Criptografia {
    private final SecretKey chave;
    private final SecureRandom aleatorio = new SecureRandom();

    Criptografia() {
        try { KeyGenerator gerador = KeyGenerator.getInstance("AES"); gerador.init(256); chave = gerador.generateKey(); }
        catch (Exception erro) { throw new IllegalStateException("Não foi possível inicializar AES.", erro); }
    }
    String criptografar(String texto) {
        try {
            byte[] nonce = new byte[12]; aleatorio.nextBytes(nonce);
            Cipher cifra = Cipher.getInstance("AES/GCM/NoPadding"); cifra.init(Cipher.ENCRYPT_MODE, chave, new GCMParameterSpec(128, nonce));
            byte[] cifrado = cifra.doFinal(texto.getBytes(StandardCharsets.UTF_8));
            byte[] resultado = new byte[nonce.length + cifrado.length]; System.arraycopy(nonce, 0, resultado, 0, nonce.length); System.arraycopy(cifrado, 0, resultado, nonce.length, cifrado.length);
            return Base64.getEncoder().encodeToString(resultado);
        } catch (Exception erro) { throw new IllegalStateException("Falha ao criptografar arquivo.", erro); }
    }
    String descriptografar(String texto) {
        try {
            byte[] dados = Base64.getDecoder().decode(texto), nonce = new byte[12], cifrado = new byte[dados.length - 12];
            System.arraycopy(dados, 0, nonce, 0, 12); System.arraycopy(dados, 12, cifrado, 0, cifrado.length);
            Cipher cifra = Cipher.getInstance("AES/GCM/NoPadding"); cifra.init(Cipher.DECRYPT_MODE, chave, new GCMParameterSpec(128, nonce));
            return new String(cifra.doFinal(cifrado), StandardCharsets.UTF_8);
        } catch (Exception erro) { throw new IllegalStateException("Falha ao descriptografar arquivo.", erro); }
    }
}

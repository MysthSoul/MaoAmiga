package pt.ubi.pdm.maoamiga.dominio;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.security.spec.KeySpec;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Hash do PIN com PBKDF2 e salt aleatório. O PIN em si nunca é guardado. */
public final class SegurancaPin {

    private static final String ALGORITMO = "PBKDF2WithHmacSHA256";
    private static final int ITERACOES = 20_000;
    private static final int BITS = 256;
    private static final int BYTES_SALT = 16;

    private SegurancaPin() {
    }

    public static String gerarSalt() {
        byte[] salt = new byte[BYTES_SALT];
        new SecureRandom().nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
    }

    public static String calcularHash(String pin, String salt) {
        try {
            KeySpec especificacao = new PBEKeySpec(pin.toCharArray(),
                    Base64.getDecoder().decode(salt), ITERACOES, BITS);
            byte[] hash = SecretKeyFactory.getInstance(ALGORITMO)
                    .generateSecret(especificacao).getEncoded();
            return Base64.getEncoder().encodeToString(hash);
        } catch (GeneralSecurityException e) {
            // PBKDF2WithHmacSHA256 existe em todos os Android a partir da API 26
            throw new IllegalStateException(e);
        }
    }

    /** Compara em tempo constante para não dar pistas pelo tempo de resposta. */
    public static boolean verificar(String pin, String salt, String hashGuardado) {
        if (pin == null || salt == null || hashGuardado == null) {
            return false;
        }
        byte[] calculado = calcularHash(pin, salt).getBytes();
        return MessageDigest.isEqual(calculado, hashGuardado.getBytes());
    }
}

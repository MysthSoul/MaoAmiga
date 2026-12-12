package pt.ubi.pdm.maoamiga.dominio;

import java.util.Base64;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class SegurancaPinTest {

    @Test
    public void pinCerto_eAceite() {
        String salt = SegurancaPin.gerarSalt();
        String hash = SegurancaPin.calcularHash("4827", salt);
        assertTrue(SegurancaPin.verificar("4827", salt, hash));
    }

    @Test
    public void pinErrado_eRecusado() {
        String salt = SegurancaPin.gerarSalt();
        String hash = SegurancaPin.calcularHash("4827", salt);
        assertFalse(SegurancaPin.verificar("4828", salt, hash));
    }

    @Test
    public void hashCorrespondeAoValorDeReferencia() {
        // PBKDF2-HMAC-SHA256, 20000 iteracoes, 256 bits; salt fixo apenas para o teste.
        String salt = "AAECAwQFBgcICQoLDA0ODw==";
        assertEquals("8EZh3gTrluVnImQ6l6SHsbU6eu0hTUiRnxCi81V8BfY=",
                SegurancaPin.calcularHash("4827", salt));
    }

    @Test
    public void mesmoPinComSaltsDiferentes_daHashesDiferentes() {
        assertNotEquals(SegurancaPin.calcularHash("4827", SegurancaPin.gerarSalt()),
                SegurancaPin.calcularHash("4827", SegurancaPin.gerarSalt()));
    }

    @Test
    public void semDadosGuardados_recusa() {
        assertFalse(SegurancaPin.verificar("4827", null, null));
    }

    @Test
    public void saltEHashTemTamanhosEsperados() {
        String salt = SegurancaPin.gerarSalt();
        assertEquals(16, Base64.getDecoder().decode(salt).length);
        assertEquals(32, Base64.getDecoder().decode(SegurancaPin.calcularHash("4827", salt)).length);
    }

    @Test
    public void pinCertoComOutroSalt_eRecusado() {
        String salt = "AAECAwQFBgcICQoLDA0ODw==";
        String outroSalt = "Dw4NDAsKCQgHBgUEAwIBAA==";
        assertFalse(SegurancaPin.verificar("4827", outroSalt,
                SegurancaPin.calcularHash("4827", salt)));
    }

    @Test
    public void credenciaisNulasIndividualmente_saoRecusadas() {
        String salt = SegurancaPin.gerarSalt();
        String hash = SegurancaPin.calcularHash("4827", salt);
        assertFalse(SegurancaPin.verificar(null, salt, hash));
        assertFalse(SegurancaPin.verificar("4827", null, hash));
        assertFalse(SegurancaPin.verificar("4827", salt, null));
    }
}

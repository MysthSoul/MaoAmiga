package pt.ubi.pdm.maoamiga.dominio;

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
    public void oPinNuncaFicaGuardadoEmTextoSimples() {
        String salt = SegurancaPin.gerarSalt();
        assertFalse(SegurancaPin.calcularHash("4827", salt).contains("4827"));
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
}

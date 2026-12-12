package pt.ubi.pdm.maoamiga.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import pt.ubi.pdm.maoamiga.R;
import pt.ubi.pdm.maoamiga.data.entity.Lembrete;

import org.junit.Test;

/**
 * Casos normais, limites e erros das regras de validação dos formulários.
 */
public class ValidacaoTest {

    @Test
    public void titulo() {
        assertEquals(R.string.erro_titulo_obrigatorio, Validacao.validarTitulo("   "));
        assertEquals(0, Validacao.validarTitulo("Tomar Brufen"));
        assertEquals(0, Validacao.validarTitulo(repetir('a', Validacao.MAX_TITULO)));
        assertEquals(R.string.erro_titulo_longo, Validacao.validarTitulo(repetir('a', Validacao.MAX_TITULO + 1)));
    }

    @Test
    public void intervalo() {
        assertEquals(R.string.erro_intervalo_obrigatorio, Validacao.validarIntervalo(""));
        assertEquals(R.string.erro_intervalo_invalido, Validacao.validarIntervalo("0"));
        assertEquals(0, Validacao.validarIntervalo("1"));
        assertEquals(0, Validacao.validarIntervalo("24"));
        assertEquals(R.string.erro_intervalo_invalido, Validacao.validarIntervalo("25"));
        assertEquals(R.string.erro_intervalo_invalido, Validacao.validarIntervalo("oito"));
    }

    @Test
    public void dataNoPassado_soEErroSeNaoRepetir() {
        long agora = 1_000_000L;
        assertEquals(R.string.erro_data_passado, Validacao.validarDataHora(agora - 1, Lembrete.REPETE_NUNCA, agora));
        assertEquals(0, Validacao.validarDataHora(agora - 1, Lembrete.REPETE_DIARIO, agora));
        assertEquals(0, Validacao.validarDataHora(agora + 60_000, Lembrete.REPETE_NUNCA, agora));
    }

    @Test
    public void sitio_obrigatorioEDentroDosLimites() {
        assertEquals(R.string.erro_sitio_obrigatorio, Validacao.validarSitio(null, null));
        assertEquals(R.string.erro_sitio_invalido, Validacao.validarSitio(91.0, 0.0));
        assertEquals(0, Validacao.validarSitio(40.2801, -7.5043));
    }

    @Test
    public void raio_limites() {
        assertEquals(R.string.erro_raio_invalido, Validacao.validarRaio("99"));
        assertEquals(0, Validacao.validarRaio("100"));
        assertEquals(0, Validacao.validarRaio("2000"));
        assertEquals(R.string.erro_raio_invalido, Validacao.validarRaio("2001"));
    }

    @Test
    public void pin() {
        assertEquals(R.string.erro_pin_obrigatorio, Validacao.validarPin(""));
        assertEquals(R.string.erro_pin_formato, Validacao.validarPin("123"));
        assertEquals(R.string.erro_pin_formato, Validacao.validarPin("12a4"));
        assertEquals(R.string.erro_pin_simples, Validacao.validarPin("1111"));
        assertEquals(R.string.erro_pin_simples, Validacao.validarPin("1234"));
        assertEquals(R.string.erro_pin_simples, Validacao.validarPin("9876"));
        assertEquals(0, Validacao.validarPin("4827"));
    }

    @Test
    public void confirmacaoDoPin() {
        assertEquals(R.string.erro_confirmacao_obrigatoria, Validacao.validarConfirmacaoPin("4827", ""));
        assertEquals(R.string.erro_pins_diferentes, Validacao.validarConfirmacaoPin("4827", "4828"));
        assertEquals(0, Validacao.validarConfirmacaoPin("4827", "4827"));
    }

    @Test
    public void pinsSimples() {
        assertTrue(Validacao.pinDemasiadoSimples("0000"));
        assertTrue(Validacao.pinDemasiadoSimples("6789"));
        assertFalse(Validacao.pinDemasiadoSimples("1357"));
        assertNotEquals(0, Validacao.validarNomePessoa(""));
    }

    private static String repetir(char c, int vezes) {
        StringBuilder texto = new StringBuilder();
        for (int i = 0; i < vezes; i++) {
            texto.append(c);
        }
        return texto.toString();
    }

    @Test
    public void email_formatoSimples() {
        assertEquals(R.string.erro_email_obrigatorio, Validacao.validarEmail(" "));
        assertEquals(R.string.erro_email_invalido, Validacao.validarEmail("ana@gmail"));
        assertEquals(0, Validacao.validarEmail("ana@gmail.com"));
    }

    @Test
    public void palavraPasse_minimoDe6() {
        assertEquals(R.string.erro_palavra_passe_fraca, Validacao.validarPalavraPasse("12345"));
        assertEquals(0, Validacao.validarPalavraPasse("123456"));
    }

    @Test
    public void codigoLigacao_aceitaEspacos() {
        assertEquals(0, Validacao.validarCodigoLigacao("482 913"));
        assertEquals("482913", Validacao.limparCodigo(" 482 913 "));
        assertEquals(R.string.erro_codigo_invalido, Validacao.validarCodigoLigacao("48291"));
        assertEquals(R.string.erro_codigo_invalido, Validacao.validarCodigoLigacao("48291a"));
    }

    @Test
    public void descricao_opcionalEComLimite() {
        assertEquals(0, Validacao.validarDescricao(null));
        assertEquals(0, Validacao.validarDescricao(repetir('a', Validacao.MAX_DESCRICAO)));
        assertEquals(R.string.erro_descricao_longa,
                Validacao.validarDescricao(repetir('a', Validacao.MAX_DESCRICAO + 1)));
    }

    @Test
    public void nomeLugar_obrigatorioEComLimite() {
        assertEquals(R.string.erro_nome_lugar_obrigatorio, Validacao.validarNomeLugar(null));
        assertEquals(0, Validacao.validarNomeLugar(repetir('a', Validacao.MAX_NOME_LUGAR)));
        assertEquals(R.string.erro_nome_lugar_longo,
                Validacao.validarNomeLugar(repetir('a', Validacao.MAX_NOME_LUGAR + 1)));
    }

    @Test
    public void coordenadas_limitesGeograficos() {
        assertEquals(0, Validacao.validarSitio(-90.0, -180.0));
        assertEquals(0, Validacao.validarSitio(90.0, 180.0));
        assertEquals(R.string.erro_sitio_invalido, Validacao.validarSitio(-90.01, 0.0));
        assertEquals(R.string.erro_sitio_invalido, Validacao.validarSitio(0.0, 180.01));
        assertEquals(R.string.erro_sitio_obrigatorio, Validacao.validarSitio(0.0, null));
    }

    @Test
    public void intervaloEValorExcessivo_naoCausamExcecao() {
        assertEquals(R.string.erro_intervalo_invalido, Validacao.validarIntervalo("999999999999"));
        assertEquals(R.string.erro_raio_invalido, Validacao.validarRaio("999999999999"));
    }

    @Test
    public void lembreteUnico_naoAceitaHoraIgualAoPresente() {
        long agora = 1_000_000L;
        assertEquals(R.string.erro_data_passado,
                Validacao.validarDataHora(agora, Lembrete.REPETE_NUNCA, agora));
        assertEquals(0, Validacao.validarDataHora(agora + 1, Lembrete.REPETE_NUNCA, agora));
    }
}

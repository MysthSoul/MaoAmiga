package pt.ubi.pdm.maoamiga.dominio;

import static org.junit.Assert.assertEquals;

import pt.ubi.pdm.maoamiga.data.entity.Lembrete;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.Calendar;
import java.util.TimeZone;

/**
 * Testes unitários (correm no PC, sem emulador): botão direito na pasta "test" → Run Tests.
 */
public class CalculadoraOcorrenciasTest {

    private TimeZone fusoAnterior;

    @After
    public void restaurarFusoHorario() {
        TimeZone.setDefault(fusoAnterior);
    }

    @Before
    public void fusoHorarioPortugal() {
        fusoAnterior = TimeZone.getDefault();
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Lisbon"));
    }

    private static long instante(int ano, int mes, int dia, int hora, int minuto) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(ano, mes - 1, dia, hora, minuto);
        return c.getTimeInMillis();
    }

    private static Lembrete lembrete(long inicio, int repeticao) {
        Lembrete l = new Lembrete();
        l.dataHoraInicio = inicio;
        l.repeticao = repeticao;
        return l;
    }

    @Test
    public void naoRepetir_noFuturo_devolveInicio() {
        long inicio = instante(2026, 3, 1, 9, 0);
        assertEquals(inicio, CalculadoraOcorrencias.proxima(
                lembrete(inicio, Lembrete.REPETE_NUNCA), instante(2026, 2, 1, 0, 0)));
    }

    @Test
    public void naoRepetir_noPassado_naoVoltaATocar() {
        long inicio = instante(2026, 3, 1, 9, 0);
        assertEquals(-1, CalculadoraOcorrencias.proxima(
                lembrete(inicio, Lembrete.REPETE_NUNCA), instante(2026, 3, 2, 0, 0)));
    }

    @Test
    public void diario_mantemAHoraDepoisDaMudancaParaHoraDeVerao() {
        long inicio = instante(2026, 3, 1, 9, 0);
        assertEquals(instante(2026, 3, 31, 9, 0), CalculadoraOcorrencias.proxima(
                lembrete(inicio, Lembrete.REPETE_DIARIO), instante(2026, 3, 30, 10, 0)));
    }

    @Test
    public void semanal_devolveOMesmoDiaDaSemana() {
        long inicio = instante(2026, 10, 1, 9, 0); // quinta-feira
        assertEquals(instante(2026, 11, 26, 9, 0), CalculadoraOcorrencias.proxima(
                lembrete(inicio, Lembrete.REPETE_SEMANAL), instante(2026, 11, 21, 19, 0)));
    }

    @Test
    public void intervalo_de8em8Horas() {
        Lembrete l = lembrete(instante(2026, 11, 21, 8, 0), Lembrete.REPETE_INTERVALO);
        l.intervaloHoras = 8;
        assertEquals(instante(2026, 11, 22, 0, 0),
                CalculadoraOcorrencias.proxima(l, instante(2026, 11, 21, 19, 0)));
    }

    @Test
    public void entre_devolveTodasAsOcorrenciasDoDia() {
        Lembrete l = lembrete(instante(2026, 11, 20, 8, 0), Lembrete.REPETE_INTERVALO);
        l.intervaloHoras = 8;
        java.util.List<Long> hoje = CalculadoraOcorrencias.entre(l,
                instante(2026, 11, 21, 0, 0), instante(2026, 11, 22, 0, 0));
        assertEquals(3, hoje.size());
        assertEquals(Long.valueOf(instante(2026, 11, 21, 0, 0)), hoje.get(0));
        assertEquals(Long.valueOf(instante(2026, 11, 21, 16, 0)), hoje.get(2));
    }

    @Test
    public void entre_lembreteDeUmaVezNoutroDia_naoApareceHoje() {
        Lembrete l = lembrete(instante(2026, 11, 25, 9, 0), Lembrete.REPETE_NUNCA);
        assertEquals(0, CalculadoraOcorrencias.entre(l,
                instante(2026, 11, 21, 0, 0), instante(2026, 11, 22, 0, 0)).size());
    }

    @Test
    public void diario_naPassagemDoAno() {
        Lembrete l = lembrete(instante(2026, 12, 31, 9, 0), Lembrete.REPETE_DIARIO);
        assertEquals(instante(2027, 1, 1, 9, 0),
                CalculadoraOcorrencias.proxima(l, instante(2026, 12, 31, 9, 0)));
    }

    @Test
    public void diario_incluiDia29DeFevereiro() {
        Lembrete l = lembrete(instante(2028, 2, 28, 9, 0), Lembrete.REPETE_DIARIO);
        assertEquals(instante(2028, 2, 29, 9, 0),
                CalculadoraOcorrencias.proxima(l, instante(2028, 2, 28, 9, 0)));
    }

    @Test
    public void diario_mantemAHoraNaMudancaParaInverno() {
        Lembrete l = lembrete(instante(2026, 10, 24, 9, 0), Lembrete.REPETE_DIARIO);
        assertEquals(instante(2026, 10, 25, 9, 0),
                CalculadoraOcorrencias.proxima(l, instante(2026, 10, 24, 9, 0)));
    }

    @Test
    public void entre_incluiInicioMasExcluiFim() {
        long inicio = instante(2026, 11, 21, 0, 0);
        Lembrete l = lembrete(inicio, Lembrete.REPETE_INTERVALO);
        l.intervaloHoras = 12;
        assertEquals(java.util.Arrays.asList(inicio, instante(2026, 11, 21, 12, 0)),
                CalculadoraOcorrencias.entre(l, inicio, instante(2026, 11, 22, 0, 0)));
    }

    @Test
    public void intervaloInvalido_naoCalculaRepeticao() {
        long inicio = instante(2026, 11, 21, 9, 0);
        Lembrete l = lembrete(inicio, Lembrete.REPETE_INTERVALO);
        l.intervaloHoras = 0;
        assertEquals(-1, CalculadoraOcorrencias.proxima(l, inicio));
        l.intervaloHoras = -1;
        assertEquals(-1, CalculadoraOcorrencias.proxima(l, inicio));
    }

    /** Lembrete diário à 01:30: na noite da hora de verão a 01:30 não existe, mas nos dias seguintes volta à 01:30. */
    @Test
    public void diario_depoisDaHoraQueNaoExiste_voltaAHoraCerta() {
        Lembrete l = lembrete(instante(2026, 3, 1, 1, 30), Lembrete.REPETE_DIARIO);
        assertEquals(instante(2026, 3, 30, 1, 30),
                CalculadoraOcorrencias.proxima(l, instante(2026, 3, 29, 12, 0)));
        assertEquals(instante(2026, 3, 31, 1, 30),
                CalculadoraOcorrencias.proxima(l, instante(2026, 3, 30, 12, 0)));
    }
}

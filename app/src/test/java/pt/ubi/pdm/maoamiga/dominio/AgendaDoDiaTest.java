package pt.ubi.pdm.maoamiga.dominio;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import pt.ubi.pdm.maoamiga.data.entity.Lembrete;
import pt.ubi.pdm.maoamiga.data.entity.Registo;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.TimeZone;

/**
 * Testa o que o ecrã "Hoje" mostra: progresso, destaque e lista "Mais tarde hoje".
 */
public class AgendaDoDiaTest {

    private long inicioDia;
    private long fimDia;

    private TimeZone fusoAnterior;

    @After
    public void restaurarFusoHorario() {
        TimeZone.setDefault(fusoAnterior);
    }

    @Before
    public void preparar() {
        fusoAnterior = TimeZone.getDefault();
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Lisbon"));
        inicioDia = instante(21, 0, 0);
        fimDia = instante(22, 0, 0);
    }

    private static long instante(int dia, int hora, int minuto) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(2026, Calendar.NOVEMBER, dia, hora, minuto);
        return c.getTimeInMillis();
    }

    private static Lembrete porHora(long id, long inicio, int repeticao) {
        Lembrete l = new Lembrete();
        l.id = id;
        l.dataHoraInicio = inicio;
        l.repeticao = repeticao;
        return l;
    }

    private static Registo feito(long lembreteId, long previsto) {
        Registo r = new Registo();
        r.lembreteId = lembreteId;
        r.dataHoraPrevista = previsto;
        r.estado = Registo.ESTADO_FEITO;
        return r;
    }

    @Test
    public void contaFeitasETotalDoDia() {
        Lembrete manha = porHora(1, instante(1, 9, 0), Lembrete.REPETE_DIARIO);
        Lembrete tarde = porHora(2, instante(1, 14, 0), Lembrete.REPETE_DIARIO);
        List<Registo> registos = Collections.singletonList(feito(1, instante(21, 9, 0)));

        AgendaDoDia agenda = AgendaDoDia.calcular(Arrays.asList(manha, tarde), registos, inicioDia, fimDia);

        assertEquals(2, agenda.getTotal());
        assertEquals(1, agenda.getFeitas());
        assertEquals(1, agenda.getEmFalta());
        assertSame(tarde, agenda.getDestaque().lembrete);
    }

    @Test
    public void registoAdiado_naoContaComoFeito() {
        Lembrete l = porHora(1, instante(1, 9, 0), Lembrete.REPETE_DIARIO);
        Registo adiado = feito(1, instante(21, 9, 0));
        adiado.estado = Registo.ESTADO_ADIADO;

        AgendaDoDia agenda = AgendaDoDia.calcular(Collections.singletonList(l),
                Collections.singletonList(adiado), inicioDia, fimDia);

        assertEquals(0, agenda.getFeitas());
    }

    @Test
    public void lembreteDeUmaVezJaFeito_continuaNoProgresso() {
        Lembrete l = porHora(1, instante(21, 10, 0), Lembrete.REPETE_NUNCA);
        l.ativo = false; // fica inativo depois de "Já tomei"
        AgendaDoDia agenda = AgendaDoDia.calcular(Collections.singletonList(l),
                Collections.singletonList(feito(1, instante(21, 10, 0))), inicioDia, fimDia);

        assertEquals(1, agenda.getTotal());
        assertEquals(1, agenda.getFeitas());
        assertNull(agenda.getDestaque());
    }

    @Test
    public void lembretePausado_naoAparece() {
        Lembrete l = porHora(1, instante(1, 9, 0), Lembrete.REPETE_DIARIO);
        l.ativo = false;
        AgendaDoDia agenda = AgendaDoDia.calcular(Collections.singletonList(l),
                new ArrayList<>(), inicioDia, fimDia);

        assertEquals(0, agenda.getTotal());
    }

    @Test
    public void lembretesPorLocal_vaoParaMaisTarde_semContarNoProgresso() {
        Lembrete local = new Lembrete();
        local.id = 3;
        local.tipoGatilho = Lembrete.GATILHO_LOCAL;
        Lembrete manha = porHora(1, instante(1, 9, 0), Lembrete.REPETE_DIARIO);
        Lembrete noite = porHora(2, instante(1, 21, 0), Lembrete.REPETE_DIARIO);

        AgendaDoDia agenda = AgendaDoDia.calcular(Arrays.asList(local, noite, manha),
                new ArrayList<>(), inicioDia, fimDia);

        assertEquals(2, agenda.getTotal());
        assertSame(manha, agenda.getDestaque().lembrete);
        assertEquals(2, agenda.getMaisTarde().size());
        assertSame(noite, agenda.getMaisTarde().get(0).lembrete);
        assertSame(local, agenda.getMaisTarde().get(1).lembrete);
    }

    @Test
    public void fimDoDia_temEm25HorasNoDiaDaMudancaDeHora() {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(2026, Calendar.OCTOBER, 25, 12, 0); // em Portugal a hora muda neste dia
        long inicio = AgendaDoDia.inicioDoDia(c.getTimeInMillis());
        assertEquals(25L * 60 * 60 * 1000, AgendaDoDia.fimDoDia(inicio) - inicio);
    }

    @Test
    public void semLembretes_agendaVazia() {
        AgendaDoDia agenda = AgendaDoDia.calcular(Collections.emptyList(),
                Collections.emptyList(), inicioDia, fimDia);
        assertTrue(agenda.isVazia());
        assertEquals(0, agenda.getTotal());
        assertEquals(0, agenda.getEmFalta());
        assertNull(agenda.getDestaque());
        assertTrue(agenda.getMaisTarde().isEmpty());
    }

    @Test
    public void registosDuplicados_naoInflacionamProgresso() {
        Lembrete l = porHora(1, instante(21, 9, 0), Lembrete.REPETE_DIARIO);
        AgendaDoDia agenda = AgendaDoDia.calcular(Collections.singletonList(l),
                Arrays.asList(feito(1, instante(21, 9, 0)), feito(1, instante(21, 9, 0))),
                inicioDia, fimDia);
        assertEquals(1, agenda.getTotal());
        assertEquals(1, agenda.getFeitas());
        assertEquals(0, agenda.getEmFalta());
    }

    @Test
    public void ocorrenciasDoMesmoLembrete_saoIndependentes() {
        Lembrete l = porHora(1, instante(21, 8, 0), Lembrete.REPETE_INTERVALO);
        l.intervaloHoras = 8;
        AgendaDoDia agenda = AgendaDoDia.calcular(Collections.singletonList(l),
                Collections.singletonList(feito(1, instante(21, 8, 0))), inicioDia, fimDia);
        assertEquals(2, agenda.getTotal());
        assertEquals(1, agenda.getFeitas());
        assertEquals(instante(21, 16, 0), agenda.getDestaque().instante);
    }

    @Test
    public void diaDaMudancaParaVerao_tem23Horas() {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(2026, Calendar.MARCH, 29, 12, 0);
        long inicio = AgendaDoDia.inicioDoDia(c.getTimeInMillis());
        assertEquals(23L * 60 * 60 * 1000, AgendaDoDia.fimDoDia(inicio) - inicio);
    }
}

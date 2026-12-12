package pt.ubi.pdm.maoamiga.remoto;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import pt.ubi.pdm.maoamiga.data.entity.Lembrete;
import pt.ubi.pdm.maoamiga.data.entity.Lugar;
import pt.ubi.pdm.maoamiga.data.entity.Registo;

import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

public class ConversorRemotoTest {

    private static Lembrete exemplo() {
        Lembrete lembrete = new Lembrete();
        lembrete.id = 7;
        lembrete.idRemoto = "abc";
        lembrete.titulo = "Tomar Brufen";
        lembrete.descricao = "Depois do almoço";
        lembrete.categoria = Lembrete.CATEGORIA_MEDICACAO;
        lembrete.dataHoraInicio = 1_800_000_000_000L;
        lembrete.repeticao = Lembrete.REPETE_INTERVALO;
        lembrete.intervaloHoras = 8;
        lembrete.modoAlerta = Lembrete.ALERTA_ALARME;
        lembrete.ativo = false;
        lembrete.atualizadoEm = 123;
        return lembrete;
    }

    @Test
    public void lembrete_idaEVoltaMantemOsCampos() {
        Map<String, Object> mapa = ConversorRemoto.lembreteParaMapa(exemplo(), null, ConversorRemoto.AUTOR_PACIENTE);
        Lembrete copia = ConversorRemoto.mapaParaLembrete(mapa, "abc", 3);

        assertEquals(3, copia.id);
        assertEquals("abc", copia.idRemoto);
        assertEquals("Tomar Brufen", copia.titulo);
        assertEquals("Depois do almoço", copia.descricao);
        assertEquals(1_800_000_000_000L, copia.dataHoraInicio);
        assertEquals(Lembrete.REPETE_INTERVALO, copia.repeticao);
        assertEquals(8, copia.intervaloHoras);
        assertEquals(Lembrete.ALERTA_ALARME, copia.modoAlerta);
        assertFalse(copia.ativo);
        assertEquals(123, copia.atualizadoEm);
        assertFalse(ConversorRemoto.alteradoPeloCuidador(mapa));
        assertFalse(ConversorRemoto.eliminado(mapa));
    }

    @Test
    public void numerosDoFirestore_aceitaLongEDouble() {
        // O Firestore devolve inteiros como Long; um valor escrito à mão na consola pode vir como Double
        Map<String, Object> mapa = new HashMap<>();
        mapa.put(ConversorRemoto.TITULO, "X");
        mapa.put(ConversorRemoto.CATEGORIA, 2L);
        mapa.put(ConversorRemoto.INTERVALO_HORAS, 6.0);
        Lembrete lembrete = ConversorRemoto.mapaParaLembrete(mapa, "id", 1);

        assertEquals(2, lembrete.categoria);
        assertEquals(6, lembrete.intervaloHoras);
        assertTrue(lembrete.ativo); // se o campo faltar, fica o valor por omissão
        assertNull(lembrete.descricao);
    }

    @Test
    public void registo_idaEVolta() {
        Registo registo = new Registo();
        registo.dataHoraPrevista = 1000;
        registo.estado = Registo.ESTADO_ADIADO;
        registo.dataHoraResposta = 2000;
        Map<String, Object> mapa = ConversorRemoto.registoParaMapa(registo, "abc");
        Registo copia = ConversorRemoto.mapaParaRegisto(mapa, 9);

        assertEquals("abc", ConversorRemoto.idLembreteDoRegisto(mapa));
        assertEquals(9, copia.lembreteId);
        assertEquals(1000, copia.dataHoraPrevista);
        assertEquals(Registo.ESTADO_ADIADO, copia.estado);
    }

    @Test
    public void lugar_vaiCopiadoNoLembreteEVolta() {
        Lugar farmacia = new Lugar();
        farmacia.nome = "Farmácia";
        farmacia.latitude = 40.2801;
        farmacia.longitude = -7.5043;
        farmacia.raioMetros = 200;
        Lembrete lembrete = exemplo();
        lembrete.tipoGatilho = Lembrete.GATILHO_LOCAL;

        Lugar copia = ConversorRemoto.lerLugar(
                ConversorRemoto.lembreteParaMapa(lembrete, farmacia, ConversorRemoto.AUTOR_CUIDADOR));

        assertNotNull(copia);
        assertEquals("Farmácia", copia.nome);
        assertEquals(200, copia.raioMetros);
        assertTrue(ConversorRemoto.mesmoLugar(farmacia, copia));
        assertNull(ConversorRemoto.lerLugar(ConversorRemoto.lembreteParaMapa(exemplo(), null,
                ConversorRemoto.AUTOR_PACIENTE)));
    }

    @Test
    public void mesmoLugar_exigeMesmoNomeEPontoPerto() {
        Lugar a = new Lugar();
        a.nome = "Casa";
        a.latitude = 40.0;
        a.longitude = -7.0;
        Lugar b = new Lugar();
        b.nome = "casa";
        b.latitude = 40.00005;
        b.longitude = -7.0;
        assertTrue(ConversorRemoto.mesmoLugar(a, b));
        b.latitude = 40.01;
        assertFalse(ConversorRemoto.mesmoLugar(a, b));
    }

    @Test
    public void alertaNovo_comecaPorVerEIdentificaOcorrencia() {
        Map<String, Object> mapa = ConversorRemoto.alertaParaMapa(exemplo(), 1000L, 2000L);
        assertEquals("abc", mapa.get(ConversorRemoto.ID_LEMBRETE));
        assertEquals("Tomar Brufen", mapa.get(ConversorRemoto.TITULO));
        assertEquals(Long.valueOf(1000L), mapa.get(ConversorRemoto.PREVISTO));
        assertEquals(Long.valueOf(2000L), mapa.get(ConversorRemoto.CRIADO_EM));
        assertEquals(Boolean.FALSE, mapa.get(ConversorRemoto.VISTO));
    }

    @Test
    public void copiarDadosRemotos_preservaIdsLocais() {
        Lembrete local = exemplo();
        local.id = 42;
        local.lugarId = 9L;
        Map<String, Object> mapa = ConversorRemoto.lembreteParaMapa(exemplo(), null,
                ConversorRemoto.AUTOR_CUIDADOR);
        mapa.put(ConversorRemoto.TITULO, "Novo titulo");
        ConversorRemoto.copiarParaLembrete(mapa, "novo-id", local);
        assertEquals(42, local.id);
        assertEquals(Long.valueOf(9), local.lugarId);
        assertEquals("novo-id", local.idRemoto);
        assertEquals("Novo titulo", local.titulo);
        assertTrue(ConversorRemoto.alteradoPeloCuidador(mapa));
    }

    @Test
    public void lugarIncompleto_naoEConvertido() {
        Map<String, Object> mapa = new HashMap<>();
        mapa.put(ConversorRemoto.LUGAR_NOME, "Farmacia");
        mapa.put(ConversorRemoto.LUGAR_LATITUDE, 40.0);
        assertNull(ConversorRemoto.lerLugar(mapa));
        mapa.put(ConversorRemoto.LUGAR_LONGITUDE, "-7.0");
        assertNull(ConversorRemoto.lerLugar(mapa));
    }

    @Test
    public void eliminacaoRemota_soReconheceBooleanoVerdadeiro() {
        Map<String, Object> mapa = new HashMap<>();
        assertFalse(ConversorRemoto.eliminado(mapa));
        mapa.put(ConversorRemoto.ELIMINADO, "true");
        assertFalse(ConversorRemoto.eliminado(mapa));
        mapa.put(ConversorRemoto.ELIMINADO, true);
        assertTrue(ConversorRemoto.eliminado(mapa));
    }
}

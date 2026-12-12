package pt.ubi.pdm.maoamiga.remoto;

import pt.ubi.pdm.maoamiga.data.entity.Lembrete;
import pt.ubi.pdm.maoamiga.data.entity.Lugar;
import pt.ubi.pdm.maoamiga.data.entity.Registo;

import java.util.HashMap;
import java.util.Map;

/**
 * Converte lembretes e registos entre a Room e os documentos do Firestore.
 * Só usa Map (Java puro), por isso é testado com testes unitários normais.
 * <p>
 * Os ids locais (long da Room) não saem do telemóvel: no Firestore o lembrete é identificado
 * pelo idRemoto, e o lugar de um lembrete por local vai copiado dentro dele (nome, ponto e raio),
 * para o cuidador o ver no mapa e o paciente o poder criar quando é o cuidador a escolhê-lo.
 */
public final class ConversorRemoto {

    // Quem fez a última alteração: o paciente só aplica o que vem do cuidador, e vice-versa
    public static final String AUTOR_PACIENTE = "paciente";
    public static final String AUTOR_CUIDADOR = "cuidador";

    // Campos dos documentos de lembretes
    public static final String TITULO = "titulo";
    public static final String DESCRICAO = "descricao";
    public static final String CATEGORIA = "categoria";
    public static final String TIPO_GATILHO = "tipoGatilho";
    public static final String DATA_HORA_INICIO = "dataHoraInicio";
    public static final String REPETICAO = "repeticao";
    public static final String INTERVALO_HORAS = "intervaloHoras";
    public static final String EVENTO_LOCAL = "eventoLocal";
    public static final String MODO_ALERTA = "modoAlerta";
    public static final String ATIVO = "ativo";
    public static final String CRIADO_POR = "criadoPor";
    public static final String CRIADO_EM = "criadoEm";
    public static final String ATUALIZADO_EM = "atualizadoEm";
    public static final String ALTERADO_POR = "alteradoPor";
    public static final String LUGAR_NOME = "lugarNome";
    public static final String LUGAR_LATITUDE = "lugarLatitude";
    public static final String LUGAR_LONGITUDE = "lugarLongitude";
    public static final String LUGAR_RAIO = "lugarRaio";
    public static final String LUGAR_MORADA = "lugarMorada";
    /** Marca de "eliminado pelo cuidador": o paciente apaga-o localmente e depois apaga o documento. */
    public static final String ELIMINADO = "eliminado";

    // Campos dos documentos de registos e alertas
    public static final String ID_LEMBRETE = "idLembrete";
    public static final String PREVISTO = "previsto";
    public static final String ESTADO = "estado";
    public static final String RESPONDIDO_EM = "respondidoEm";
    public static final String VISTO = "visto";

    private ConversorRemoto() {
    }

    /** @param lugar o lugar de um lembrete por local, ou null nos lembretes por hora */
    public static Map<String, Object> lembreteParaMapa(Lembrete lembrete, Lugar lugar, String autor) {
        Map<String, Object> mapa = new HashMap<>();
        mapa.put(TITULO, lembrete.titulo);
        mapa.put(DESCRICAO, lembrete.descricao);
        mapa.put(CATEGORIA, lembrete.categoria);
        mapa.put(TIPO_GATILHO, lembrete.tipoGatilho);
        mapa.put(DATA_HORA_INICIO, lembrete.dataHoraInicio);
        mapa.put(REPETICAO, lembrete.repeticao);
        mapa.put(INTERVALO_HORAS, lembrete.intervaloHoras);
        mapa.put(EVENTO_LOCAL, lembrete.eventoLocal);
        mapa.put(MODO_ALERTA, lembrete.modoAlerta);
        mapa.put(ATIVO, lembrete.ativo);
        mapa.put(CRIADO_POR, lembrete.criadoPor);
        mapa.put(CRIADO_EM, lembrete.criadoEm);
        mapa.put(ATUALIZADO_EM, lembrete.atualizadoEm);
        mapa.put(ALTERADO_POR, autor);
        if (lugar != null) {
            mapa.put(LUGAR_NOME, lugar.nome);
            mapa.put(LUGAR_LATITUDE, lugar.latitude);
            mapa.put(LUGAR_LONGITUDE, lugar.longitude);
            mapa.put(LUGAR_RAIO, lugar.raioMetros);
            mapa.put(LUGAR_MORADA, lugar.morada);
        }
        mapa.put(ELIMINADO, false);
        return mapa;
    }

    /**
     * Copia os campos do documento para "destino" (um lembrete novo ou o que já existe na Room).
     * O lugar não é copiado: nos lembretes por local continua o lugar que o paciente escolheu.
     */
    public static void copiarParaLembrete(Map<String, Object> mapa, String idRemoto, Lembrete destino) {
        destino.idRemoto = idRemoto;
        destino.titulo = texto(mapa.get(TITULO), "");
        destino.descricao = texto(mapa.get(DESCRICAO), null);
        destino.categoria = inteiro(mapa.get(CATEGORIA), Lembrete.CATEGORIA_OUTRO);
        destino.tipoGatilho = inteiro(mapa.get(TIPO_GATILHO), Lembrete.GATILHO_HORA);
        destino.dataHoraInicio = longo(mapa.get(DATA_HORA_INICIO));
        destino.repeticao = inteiro(mapa.get(REPETICAO), Lembrete.REPETE_NUNCA);
        destino.intervaloHoras = inteiro(mapa.get(INTERVALO_HORAS), 0);
        destino.eventoLocal = inteiro(mapa.get(EVENTO_LOCAL), Lembrete.EVENTO_ENTRAR);
        destino.modoAlerta = inteiro(mapa.get(MODO_ALERTA), Lembrete.ALERTA_NOTIFICACAO);
        destino.ativo = booleano(mapa.get(ATIVO), true);
        destino.criadoPor = texto(mapa.get(CRIADO_POR), null);
        destino.criadoEm = longo(mapa.get(CRIADO_EM));
        destino.atualizadoEm = longo(mapa.get(ATUALIZADO_EM));
    }

    public static Lembrete mapaParaLembrete(Map<String, Object> mapa, String idRemoto, long idLocal) {
        Lembrete lembrete = new Lembrete();
        lembrete.id = idLocal;
        copiarParaLembrete(mapa, idRemoto, lembrete);
        return lembrete;
    }

    public static boolean alteradoPeloCuidador(Map<String, Object> mapa) {
        return AUTOR_CUIDADOR.equals(mapa.get(ALTERADO_POR));
    }

    public static boolean eliminado(Map<String, Object> mapa) {
        return booleano(mapa.get(ELIMINADO), false);
    }

    /** O lugar copiado no documento (id 0, ainda sem estar na Room), ou null se não tiver. */
    public static Lugar lerLugar(Map<String, Object> mapa) {
        Object latitude = mapa.get(LUGAR_LATITUDE);
        Object longitude = mapa.get(LUGAR_LONGITUDE);
        String nome = texto(mapa.get(LUGAR_NOME), null);
        if (nome == null || !(latitude instanceof Number) || !(longitude instanceof Number)) {
            return null;
        }
        Lugar lugar = new Lugar();
        lugar.nome = nome;
        lugar.latitude = ((Number) latitude).doubleValue();
        lugar.longitude = ((Number) longitude).doubleValue();
        lugar.raioMetros = inteiro(mapa.get(LUGAR_RAIO), 150);
        lugar.morada = texto(mapa.get(LUGAR_MORADA), null);
        return lugar;
    }

    /** Dois lugares são o mesmo se tiverem o mesmo nome e o mesmo ponto (com uma margem de ~10 m). */
    public static boolean mesmoLugar(Lugar a, Lugar b) {
        final double margem = 0.0001; // cerca de 10 metros
        return a.nome.equalsIgnoreCase(b.nome)
                && Math.abs(a.latitude - b.latitude) < margem
                && Math.abs(a.longitude - b.longitude) < margem;
    }

    public static Map<String, Object> registoParaMapa(Registo registo, String idRemotoLembrete) {
        Map<String, Object> mapa = new HashMap<>();
        mapa.put(ID_LEMBRETE, idRemotoLembrete);
        mapa.put(PREVISTO, registo.dataHoraPrevista);
        mapa.put(ESTADO, registo.estado);
        mapa.put(RESPONDIDO_EM, registo.dataHoraResposta);
        return mapa;
    }

    public static Registo mapaParaRegisto(Map<String, Object> mapa, long idLocalLembrete) {
        Registo registo = new Registo();
        registo.lembreteId = idLocalLembrete;
        registo.dataHoraPrevista = longo(mapa.get(PREVISTO));
        registo.estado = inteiro(mapa.get(ESTADO), Registo.ESTADO_FEITO);
        registo.dataHoraResposta = longo(mapa.get(RESPONDIDO_EM));
        return registo;
    }

    public static String idLembreteDoRegisto(Map<String, Object> mapa) {
        return texto(mapa.get(ID_LEMBRETE), null);
    }

    public static Map<String, Object> alertaParaMapa(Lembrete lembrete, long previsto, long agora) {
        Map<String, Object> mapa = new HashMap<>();
        mapa.put(ID_LEMBRETE, lembrete.idRemoto);
        mapa.put(TITULO, lembrete.titulo);
        mapa.put(PREVISTO, previsto);
        mapa.put(CRIADO_EM, agora);
        mapa.put(VISTO, false);
        return mapa;
    }

    // ---------- Leitura tolerante: o Firestore devolve números como Long ou Double ----------

    static String texto(Object valor, String porOmissao) {
        return valor instanceof String ? (String) valor : porOmissao;
    }

    static int inteiro(Object valor, int porOmissao) {
        return valor instanceof Number ? ((Number) valor).intValue() : porOmissao;
    }

    static long longo(Object valor) {
        return valor instanceof Number ? ((Number) valor).longValue() : 0;
    }

    static boolean booleano(Object valor, boolean porOmissao) {
        return valor instanceof Boolean ? (Boolean) valor : porOmissao;
    }
}

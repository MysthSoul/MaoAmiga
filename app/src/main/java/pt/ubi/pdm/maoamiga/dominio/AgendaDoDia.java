package pt.ubi.pdm.maoamiga.dominio;

import pt.ubi.pdm.maoamiga.data.entity.Lembrete;
import pt.ubi.pdm.maoamiga.data.entity.Registo;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * O que a pessoa tem para fazer num dia: as ocorrências por hora (feitas ou não),
 * os lembretes por local ativos e o progresso. É o que o ecrã "Hoje" mostra.
 */
public class AgendaDoDia {

    private final List<Ocorrencia> porHora;
    private final List<Ocorrencia> porLocal;
    private final int feitas;

    private AgendaDoDia(List<Ocorrencia> porHora, List<Ocorrencia> porLocal, int feitas) {
        this.porHora = porHora;
        this.porLocal = porLocal;
        this.feitas = feitas;
    }

    /**
     * @param lembretes todos os lembretes (os inativos só contam se tiverem sido feitos neste dia,
     *                  como um lembrete "uma vez" que fica inativo depois de feito)
     * @param registos  registos com dataHoraPrevista dentro do dia
     */
    public static AgendaDoDia calcular(List<Lembrete> lembretes, List<Registo> registos,
                                       long inicioDia, long fimDia) {
        Set<String> feitosNoDia = new HashSet<>();
        Set<Long> lembretesComFeito = new HashSet<>();
        for (Registo registo : registos) {
            if (registo.estado == Registo.ESTADO_FEITO) {
                feitosNoDia.add(chave(registo.lembreteId, registo.dataHoraPrevista));
                lembretesComFeito.add(registo.lembreteId);
            }
        }

        List<Ocorrencia> porHora = new ArrayList<>();
        List<Ocorrencia> porLocal = new ArrayList<>();
        int feitas = 0;
        for (Lembrete lembrete : lembretes) {
            if (lembrete.porLocal()) {
                if (lembrete.ativo) {
                    porLocal.add(new Ocorrencia(lembrete, 0, false));
                }
                continue;
            }
            if (!lembrete.ativo && !lembretesComFeito.contains(lembrete.id)) {
                continue;
            }
            for (long instante : CalculadoraOcorrencias.entre(lembrete, inicioDia, fimDia)) {
                boolean feita = feitosNoDia.contains(chave(lembrete.id, instante));
                if (feita) {
                    feitas++;
                }
                porHora.add(new Ocorrencia(lembrete, instante, feita));
            }
        }
        Collections.sort(porHora, (a, b) -> Long.compare(a.instante, b.instante));
        return new AgendaDoDia(porHora, porLocal, feitas);
    }

    public int getTotal() {
        return porHora.size();
    }

    public int getFeitas() {
        return feitas;
    }

    public int getEmFalta() {
        return porHora.size() - feitas;
    }

    /** A ocorrência por hora que deve aparecer em destaque: a mais antiga ainda por fazer. */
    public Ocorrencia getDestaque() {
        for (Ocorrencia ocorrencia : porHora) {
            if (!ocorrencia.feita) {
                return ocorrencia;
            }
        }
        return null;
    }

    /** O resto do dia: as ocorrências por fazer depois do destaque e os lembretes por local. */
    public List<Ocorrencia> getMaisTarde() {
        List<Ocorrencia> resultado = new ArrayList<>();
        Ocorrencia destaque = getDestaque();
        for (Ocorrencia ocorrencia : porHora) {
            if (!ocorrencia.feita && ocorrencia != destaque) {
                resultado.add(ocorrencia);
            }
        }
        resultado.addAll(porLocal);
        return resultado;
    }

    /** Todas as ocorrências do dia, feitas ou não, seguidas dos lembretes por local (ecrã do cuidador). */
    public List<Ocorrencia> getTodas() {
        List<Ocorrencia> resultado = new ArrayList<>(porHora);
        resultado.addAll(porLocal);
        return resultado;
    }

    public boolean isVazia() {
        return porHora.isEmpty() && porLocal.isEmpty();
    }

    public static long inicioDoDia(long instante) {
        Calendar calendario = Calendar.getInstance();
        calendario.setTimeInMillis(instante);
        calendario.set(Calendar.HOUR_OF_DAY, 0);
        calendario.set(Calendar.MINUTE, 0);
        calendario.set(Calendar.SECOND, 0);
        calendario.set(Calendar.MILLISECOND, 0);
        return calendario.getTimeInMillis();
    }

    /** Início do dia seguinte (o dia tem 23 ou 25 horas quando muda a hora). */
    public static long fimDoDia(long instante) {
        Calendar calendario = Calendar.getInstance();
        calendario.setTimeInMillis(inicioDoDia(instante));
        calendario.add(Calendar.DAY_OF_YEAR, 1);
        return calendario.getTimeInMillis();
    }

    private static String chave(long lembreteId, long instante) {
        return lembreteId + "@" + instante;
    }
}

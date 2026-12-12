package pt.ubi.pdm.maoamiga.dominio;

import pt.ubi.pdm.maoamiga.data.entity.Lembrete;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * Calcula quando toca cada ocorrência de um lembrete por hora.
 * Não usa nada do Android, por isso dá para testar no PC.
 */
public final class CalculadoraOcorrencias {

    private static final long MS_POR_HORA = 60L * 60 * 1000;
    private static final long MS_POR_DIA = 24 * MS_POR_HORA;

    /** Limite de segurança para o ciclo (no máximo há 24 ocorrências por dia). */
    private static final int MAX_OCORRENCIAS = 100;

    private CalculadoraOcorrencias() {
    }

    /**
     * @return o instante (ms) da primeira ocorrência estritamente depois de "depoisDe",
     * ou -1 se o lembrete já não volta a tocar.
     */
    public static long proxima(Lembrete lembrete, long depoisDe) {
        long inicio = lembrete.dataHoraInicio;
        if (inicio > depoisDe) {
            return inicio;
        }
        switch (lembrete.repeticao) {
            case Lembrete.REPETE_DIARIO:
                return proximaPorDias(inicio, depoisDe, 1);
            case Lembrete.REPETE_SEMANAL:
                return proximaPorDias(inicio, depoisDe, 7);
            case Lembrete.REPETE_INTERVALO:
                if (lembrete.intervaloHoras <= 0) {
                    return -1;
                }
                long passo = lembrete.intervaloHoras * MS_POR_HORA;
                long passos = (depoisDe - inicio) / passo + 1;
                return inicio + passos * passo;
            case Lembrete.REPETE_NUNCA:
            default:
                return -1;
        }
    }

    /** Todas as ocorrências no intervalo [inicio, fim), por ordem. */
    public static List<Long> entre(Lembrete lembrete, long inicio, long fim) {
        List<Long> ocorrencias = new ArrayList<>();
        long atual = proxima(lembrete, inicio - 1);
        while (atual > 0 && atual < fim && ocorrencias.size() < MAX_OCORRENCIAS) {
            ocorrencias.add(atual);
            atual = proxima(lembrete, atual);
        }
        return ocorrencias;
    }

    /**
     * Avança por dias de calendário em vez de blocos de 24 h, para manter a hora quando muda a hora.
     * Calculamos sempre a partir do início (início + n dias) e não da ocorrência anterior: assim,
     * se um dia calhar numa hora que não existe (ex.: 01:30 na mudança para a hora de verão),
     * os dias seguintes não ficam desacertados.
     */
    private static long proximaPorDias(long inicio, long depoisDe, int dias) {
        // Salta logo para perto do resultado (menos um período, por causa da mudança de hora)
        long periodosPassados = (depoisDe - inicio) / (dias * MS_POR_DIA);
        long periodo = Math.max(0, periodosPassados - 1);
        long candidato = somarDias(inicio, periodo * dias);
        while (candidato <= depoisDe) {
            periodo++;
            candidato = somarDias(inicio, periodo * dias);
        }
        return candidato;
    }

    private static long somarDias(long inicio, long dias) {
        Calendar calendario = Calendar.getInstance();
        calendario.setTimeInMillis(inicio);
        calendario.add(Calendar.DAY_OF_YEAR, (int) dias);
        return calendario.getTimeInMillis();
    }
}

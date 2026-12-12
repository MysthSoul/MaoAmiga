package pt.ubi.pdm.maoamiga.alarmes;

import android.content.Context;

import androidx.annotation.WorkerThread;

import pt.ubi.pdm.maoamiga.data.BaseDados;
import pt.ubi.pdm.maoamiga.data.entity.Lembrete;
import pt.ubi.pdm.maoamiga.data.entity.Lugar;
import pt.ubi.pdm.maoamiga.localizacao.ZonasAviso;

/**
 * Decide como cada lembrete avisa: alarme do sistema (por hora) ou zona de localização (por local).
 * O resto da app só chama esta classe, sem precisar de saber qual dos mecanismos é usado.
 */
public final class Agendador {

    private Agendador() {
    }

    /** Põe os avisos do lembrete de acordo com o seu estado atual. */
    @WorkerThread
    public static void atualizar(Context context, Lembrete lembrete) {
        GestorAlarmes.cancelar(context, lembrete.id);
        ZonasAviso.remover(context, lembrete.id);
        if (!lembrete.ativo) {
            return;
        }
        if (lembrete.porHora()) {
            GestorAlarmes.agendarProxima(context, lembrete);
        } else if (lembrete.lugarId != null) {
            Lugar lugar = BaseDados.obter(context).lugarDao().obterPorIdSync(lembrete.lugarId);
            if (lugar != null) {
                ZonasAviso.registar(context, lembrete, lugar);
            }
        }
    }

    /** Remove todos os avisos de um lembrete (alarme, zona de localização e notificação visível). */
    public static void cancelar(Context context, long lembreteId) {
        GestorAlarmes.cancelar(context, lembreteId);
        ZonasAviso.remover(context, lembreteId);
        Notificacoes.cancelar(context, lembreteId);
    }

    /**
     * Volta a agendar tudo a partir da base de dados. Necessário depois de reiniciar o telemóvel
     * (o Android apaga alarmes e geofences) e quando a pessoa autoriza a localização.
     */
    @WorkerThread
    public static void reagendarTodos(Context context) {
        for (Lembrete lembrete : BaseDados.obter(context).lembreteDao().obterAtivosSync()) {
            atualizar(context, lembrete);
        }
    }

    public static void reagendarTodosEmSegundoPlano(Context context) {
        Context app = context.getApplicationContext();
        BaseDados.EXECUTOR.execute(() -> reagendarTodos(app));
    }
}

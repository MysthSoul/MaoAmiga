package pt.ubi.pdm.maoamiga.alarmes;

import android.content.Context;
import android.util.Log;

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

    private static final String TAG = "Agendador";

    private Agendador() {
    }

    /** Põe os avisos do lembrete de acordo com o seu estado atual. */
    @WorkerThread
    public static void atualizar(Context context, Lembrete lembrete) {
        GestorAlarmes.cancelar(context, lembrete.id);
        Lugar lugar = null;
        if (lembrete.ativo && lembrete.porLocal() && lembrete.lugarId != null) {
            lugar = BaseDados.obter(context).lugarDao().obterPorIdSync(lembrete.lugarId);
        }
        if (lugar != null) {
            // Registar com o mesmo id substitui a zona anterior. Não se remove antes: a remoção e o
            // registo são assíncronos e a remoção podia chegar depois, apagando a zona nova.
            ZonasAviso.registar(context, lembrete, lugar);
        } else {
            ZonasAviso.remover(context, lembrete.id);
            if (lembrete.ativo && lembrete.porLocal()) {
                Log.w(TAG, "Lembrete " + lembrete.id + " por local sem lugar (" + lembrete.lugarId + ")");
            }
        }
        if (lembrete.ativo && lembrete.porHora()) {
            GestorAlarmes.agendarProxima(context, lembrete);
        }
        atualizarPedidoDeLocalizacao(context);
    }

    /** A app só pede a localização (serviço em primeiro plano) enquanto houver algum lembrete por local ativo. */
    @WorkerThread
    public static void atualizarPedidoDeLocalizacao(Context context) {
        boolean haPorLocal = false;
        for (Lembrete lembrete : BaseDados.obter(context).lembreteDao().obterAtivosSync()) {
            if (lembrete.porLocal() && lembrete.lugarId != null) {
                haPorLocal = true;
                break;
            }
        }
        ZonasAviso.definirPedidoDeLocalizacao(context, haPorLocal);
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

    /**
     * Chamado quando a app é aberta: regista as zonas que ficaram por registar sem autorização e
     * arranca o serviço de localização (o Android não deixa arrancá-lo com a app em segundo plano,
     * por exemplo a partir da sincronização com o cuidador).
     */
    public static void verificarAoAbrir(Context context) {
        Context app = context.getApplicationContext();
        BaseDados.EXECUTOR.execute(() -> {
            if (ZonasAviso.haPendentesParaRegistar(app)) {
                reagendarTodos(app);
            } else {
                atualizarPedidoDeLocalizacao(app);
            }
        });
    }

    public static void reagendarTodosEmSegundoPlano(Context context) {
        Context app = context.getApplicationContext();
        BaseDados.EXECUTOR.execute(() -> reagendarTodos(app));
    }
}

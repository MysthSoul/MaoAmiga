package pt.ubi.pdm.maoamiga.alarmes;

import android.content.Context;
import android.util.Log;

import androidx.annotation.WorkerThread;

import pt.ubi.pdm.maoamiga.data.BaseDados;
import pt.ubi.pdm.maoamiga.data.entity.Lembrete;
import pt.ubi.pdm.maoamiga.data.entity.Lugar;
import pt.ubi.pdm.maoamiga.localizacao.ZonasAviso;

/** Trata dos avisos de cada lembrete: alarme se for por hora, geofence se for por local. */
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
            // Nao removemos antes de registar a remoção podia chegar depois e apagar a zona nova
            // Registar com o mesmo id já substitui a antiga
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

    /** Liga o serviço de localização se houver algum lembrete por local ativo senão desliga o */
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

    /** Remove todos os avisos de um lembrete */
    public static void cancelar(Context context, long lembreteId) {
        GestorAlarmes.cancelar(context, lembreteId);
        ZonasAviso.remover(context, lembreteId);
        Notificacoes.cancelar(context, lembreteId);
    }

    /** Volta a agendar tudo o que está na base de dados (ex.: depois de reiniciar o telemóvel). */
    @WorkerThread
    public static void reagendarTodos(Context context) {
        for (Lembrete lembrete : BaseDados.obter(context).lembreteDao().obterAtivosSync()) {
            atualizar(context, lembrete);
        }
    }

    /**
     * Chamado ao abrir a app, regista as zonas que ficaram pendentes por falta de autorização e
     * arranca o serviço de localização, que o Android não deixa arrancar com a app em segundo plano.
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

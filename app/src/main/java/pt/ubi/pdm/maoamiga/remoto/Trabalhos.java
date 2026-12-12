package pt.ubi.pdm.maoamiga.remoto;

import android.content.Context;

import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import java.util.concurrent.TimeUnit;

/**
 * Tarefas periódicas do WorkManager: no paciente recebe as alterações do cuidador e no
 * cuidador verifica se há alertas novos. 15 minutos é o mínimo que o Android deixa.
 */
public final class Trabalhos {

    private static final String SINCRONIZAR = "sincronizar_paciente";
    private static final String ALERTAS = "alertas_cuidador";
    private static final long INTERVALO_MIN = 15;

    private Trabalhos() {
    }

    public static void agendar(Context context) {
        WorkManager gestor = WorkManager.getInstance(context);
        Papel.Tipo papel = Papel.obter(context);
        if (papel == Papel.Tipo.PACIENTE && Papel.pacienteLigado(context)) {
            gestor.enqueueUniquePeriodicWork(SINCRONIZAR, ExistingPeriodicWorkPolicy.KEEP,
                    pedido(SincronizarWorker.class));
        } else if (papel == Papel.Tipo.CUIDADOR) {
            gestor.enqueueUniquePeriodicWork(ALERTAS, ExistingPeriodicWorkPolicy.KEEP,
                    pedido(AlertasWorker.class));
        }
    }

    public static void cancelar(Context context) {
        WorkManager gestor = WorkManager.getInstance(context);
        gestor.cancelUniqueWork(SINCRONIZAR);
        gestor.cancelUniqueWork(ALERTAS);
    }

    private static PeriodicWorkRequest pedido(Class<? extends androidx.work.ListenableWorker> classe) {
        Constraints comRede = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build();
        return new PeriodicWorkRequest.Builder(classe, INTERVALO_MIN, TimeUnit.MINUTES)
                .setConstraints(comRede)
                .build();
    }
}
